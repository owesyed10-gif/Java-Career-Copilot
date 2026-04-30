package com.example.careercopilot.agent;

import com.example.careercopilot.agent.tool.EvaluationTool;
import com.example.careercopilot.agent.tool.QuestionTool;
import com.example.careercopilot.agent.tool.RagSearchTool;
import com.example.careercopilot.agent.tool.ReportTool;
import com.example.careercopilot.interview.*;
import com.example.careercopilot.resume.ResumePersistenceService;
import com.example.careercopilot.resume.ResumeProject;
import com.example.careercopilot.sse.SseSessionManager;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class InterviewAgent {

    private static final Logger log = LoggerFactory.getLogger(InterviewAgent.class);

    private final RagSearchTool ragSearchTool;
    private final QuestionTool questionTool;
    private final EvaluationTool evaluationTool;
    private final ReportTool reportTool;
    private final InterviewPersistenceService persistence;
    private final ResumePersistenceService resumePersistence;
    private final SseSessionManager sseManager;
    private final ObjectMapper objectMapper;

    public InterviewAgent(RagSearchTool ragSearchTool, QuestionTool questionTool,
                          EvaluationTool evaluationTool, ReportTool reportTool,
                          InterviewPersistenceService persistence, ResumePersistenceService resumePersistence,
                          SseSessionManager sseManager,
                          ObjectMapper objectMapper) {
        this.ragSearchTool = ragSearchTool;
        this.questionTool = questionTool;
        this.evaluationTool = evaluationTool;
        this.reportTool = reportTool;
        this.persistence = persistence;
        this.resumePersistence = resumePersistence;
        this.sseManager = sseManager;
        this.objectMapper = objectMapper;
    }

    public InterviewMessage generateFirstQuestion(InterviewSession session) {
        sseManager.sendAgentState(session.getId(), "GENERATING_QUESTION");
        sseManager.sendRetrievalStart(session.getId(), session.getTitle());

        QuestionTool.GeneratedQuestion gen = resumeProjectQuestion(session);
        if (gen == null) {
            String category = mapTypeToCategory(session.getInterviewType());
            List<RagSearchTool.RagChunk> ragChunks;
            try {
                ragChunks = ragSearchTool.search(session.getTitle(), category, 5);
            } catch (Exception e) {
                log.warn("RAG search failed, using template-based question", e);
                ragChunks = List.of();
            }

            ragChunks.stream().limit(3).forEach(c ->
                sseManager.sendCitation(session.getId(), c.chunkId(), c.titlePath()));

            gen = questionTool.generateMainQuestion(
                session.getInterviewType(), session.getDifficulty(), ragChunks);
        }

        InterviewMessage message = new InterviewMessage();
        message.setSessionId(session.getId());
        message.setRole("assistant");
        message.setMessageType("QUESTION");
        message.setContent(gen.question());
        message.setQuestionNo(1);
        message.setMetadata(expectedPointsToJson(gen.expectedPoints()));
        message.setCreatedAt(LocalDateTime.now());

        session.setCurrentState("QUESTIONING");
        session.setCurrentQuestionNo(1);
        persistence.saveSession(session);

        InterviewMessage saved;
        try {
            saved = persistence.saveMessage(message);
        } catch (Exception e) {
            log.error("Failed to save agent message", e);
            InterviewMessage fallback = new InterviewMessage();
            fallback.setSessionId(session.getId());
            fallback.setRole("assistant");
            fallback.setMessageType("QUESTION");
            fallback.setContent(gen.question());
            fallback.setQuestionNo(1);
            fallback.setCreatedAt(LocalDateTime.now());
            saved = persistence.saveMessage(fallback);
        }

        sseManager.sendMessageDelta(session.getId(), gen.question());
        sseManager.sendMessageDone(session.getId(), saved.getId(), "assistant");
        sseManager.sendAgentState(session.getId(), "WAITING_FOR_ANSWER");

        log.info("Agent generated first question for session {}: {}", session.getId(), gen.question());
        return saved;
    }

    public AgentResponse processAnswer(InterviewSession session, InterviewMessage userMessage) {
        sseManager.sendAgentState(session.getId(), "EVALUATING");

        List<InterviewMessage> messages = persistence.findMessages(session.getId());

        String currentQuestion = findLastAssistantQuestion(messages, session.getCurrentQuestionNo());
        List<String> expectedPoints = extractExpectedPoints(messages, session.getCurrentQuestionNo());
        boolean answeringFollowUp = isLastAssistantFollowUp(messages, session.getCurrentQuestionNo());

        String category = mapTypeToCategory(session.getInterviewType());
        List<RagSearchTool.RagChunk> ragChunks = ragSearchTool.search(currentQuestion, category, 5);

        EvaluationTool.EvaluationResult eval = evaluationTool.evaluate(
            currentQuestion, userMessage.getContent(), expectedPoints, ragChunks);

        AnswerEvaluation evaluation = new AnswerEvaluation();
        evaluation.setSessionId(session.getId());
        evaluation.setMessageId(userMessage.getId());
        evaluation.setQuestionNo(session.getCurrentQuestionNo());
        evaluation.setScore(eval.score());
        evaluation.setLevel(eval.level());
        evaluation.setHitPoints(toJsonArray(eval.hitPoints()));
        evaluation.setMissingPoints(toJsonArray(eval.missingPoints()));
        evaluation.setWrongPoints(toJsonArray(eval.wrongPoints()));
        evaluation.setSuggestion(eval.suggestion());
        evaluation.setFollowUpNeeded(eval.followUpNeeded());
        evaluation.setFollowUpQuestion(eval.followUpQuestion());
        evaluation.setCreatedAt(LocalDateTime.now());
        persistence.saveEvaluation(evaluation);

        sseManager.sendEvaluationUpdate(session.getId(), eval.score(),
            eval.hitPoints(), eval.missingPoints(), eval.suggestion());

        session.setCurrentState("EVALUATING");
        persistence.saveSession(session);

        InterviewMessage agentMessage = null;
        if (!answeringFollowUp && eval.followUpNeeded()
            && session.getCurrentQuestionNo() < session.getMaxQuestionCount()) {
            QuestionTool.GeneratedQuestion followUp = questionTool.generateFollowUpStreaming(
                currentQuestion,
                eval.missingPoints(),
                delta -> sseManager.sendMessageDelta(session.getId(), delta)
            );
            agentMessage = createAssistantMessage(session.getId(), followUp.question(),
                session.getCurrentQuestionNo(), "FOLLOW_UP", followUp.expectedPoints());
            session.setCurrentState("FOLLOW_UP");
            persistence.saveSession(session);
            sseManager.sendAgentState(session.getId(), "WAITING_FOR_ANSWER");
        } else if (session.getCurrentQuestionNo() >= session.getMaxQuestionCount()) {
            session.setCurrentState("SUMMARY");
            persistence.saveSession(session);
            sseManager.sendAgentState(session.getId(), "SUMMARY");
        } else {
            int nextQNo = session.getCurrentQuestionNo() + 1;
            QuestionTool.GeneratedQuestion nextQ = questionTool.generateMainQuestionStreaming(
                session.getInterviewType(),
                session.getDifficulty(),
                ragChunks,
                askedTopics(messages),
                delta -> sseManager.sendMessageDelta(session.getId(), delta)
            );
            agentMessage = createAssistantMessage(session.getId(), nextQ.question(),
                nextQNo, "QUESTION", nextQ.expectedPoints());
            session.setCurrentQuestionNo(nextQNo);
            session.setCurrentState("QUESTIONING");
            persistence.saveSession(session);
            sseManager.sendAgentState(session.getId(), "WAITING_FOR_ANSWER");
        }

        if (agentMessage != null) {
            sseManager.sendMessageDone(session.getId(), agentMessage.getId(), "assistant");
        }

        log.info("Agent evaluated answer for session {}: score={}", session.getId(), eval.score());

        sseManager.sendDone(session.getId());

        return new AgentResponse(evaluation, agentMessage);
    }

    public InterviewReport generateReport(InterviewSession session) {
        sseManager.sendAgentState(session.getId(), "GENERATING_REPORT");

        List<InterviewMessage> messages = persistence.findMessages(session.getId());
        List<AnswerEvaluation> evaluations = persistence.findEvaluations(session.getId());

        ReportTool.ReportData data = reportTool.generate(session.getId(), messages, evaluations);

        sseManager.sendReportSection(session.getId(), "score", "总分: " + data.totalScore());
        for (var entry : data.moduleScores().entrySet()) {
            sseManager.sendReportSection(session.getId(), "module", entry.getKey() + ": " + entry.getValue());
        }
        for (String weakness : data.weaknessPoints()) {
            sseManager.sendReportSection(session.getId(), "weakness", weakness);
        }

        InterviewReport report = new InterviewReport();
        report.setSessionId(session.getId());
        report.setTotalScore(data.totalScore());
        report.setSummary(data.summary());
        report.setModuleScores(toJsonNode(data.moduleScores()));
        report.setWeaknessPoints(toJsonArray(data.weaknessPoints()));
        report.setQuestionReviews(toJsonArray(data.questionReviews()));
        report.setReportJson(reportTool.buildReportJson(data));
        report.setCreatedAt(LocalDateTime.now());

        InterviewReport saved = persistence.saveReport(report);

        session.setTotalScore(data.totalScore());
        session.setCurrentState("FINISHED");
        session.setFinishedAt(LocalDateTime.now());
        persistence.saveSession(session);

        log.info("Agent generated report for session {}: totalScore={}", session.getId(), data.totalScore());

        sseManager.sendDone(session.getId());

        return saved;
    }

    private InterviewMessage createAssistantMessage(Long sessionId, String content, int questionNo, String type,
                                                     List<String> expectedPoints) {
        InterviewMessage msg = new InterviewMessage();
        msg.setSessionId(sessionId);
        msg.setRole("assistant");
        msg.setMessageType(type);
        msg.setContent(content);
        msg.setQuestionNo(questionNo);
        msg.setMetadata(expectedPointsToJson(expectedPoints));
        msg.setCreatedAt(LocalDateTime.now());
        return persistence.saveMessage(msg);
    }

    private QuestionTool.GeneratedQuestion resumeProjectQuestion(InterviewSession session) {
        if (!"PROJECT_DEEP_DIVE".equals(session.getInterviewType()) || session.getResumeId() == null) {
            return null;
        }
        List<ResumeProject> projects = resumePersistence.findProjectsByResume(session.getResumeId());
        for (ResumeProject project : projects) {
            List<String> questions = readJsonList(project.getDeepDiveQuestions());
            if (!questions.isEmpty()) {
                return new QuestionTool.GeneratedQuestion(
                    questions.get(0),
                    expectedPointsFromProject(project)
                );
            }
        }
        if (!projects.isEmpty()) {
            ResumeProject project = projects.get(0);
            return new QuestionTool.GeneratedQuestion(
                "请介绍一下你在「" + project.getName() + "」中的核心职责和技术难点。",
                expectedPointsFromProject(project)
            );
        }
        return null;
    }

    private List<String> expectedPointsFromProject(ResumeProject project) {
        List<String> points = new java.util.ArrayList<>();
        points.addAll(readJsonList(project.getKeywords()));
        points.addAll(readJsonList(project.getRiskPoints()));
        if (project.getRoleDesc() != null && !project.getRoleDesc().isBlank()) {
            points.add("个人职责");
        }
        if (project.getBusinessDesc() != null && !project.getBusinessDesc().isBlank()) {
            points.add("业务流程");
        }
        return points.isEmpty() ? List.of("项目背景", "技术方案", "风险处理") : points.stream().limit(8).toList();
    }

    private List<String> readJsonList(JsonNode node) {
        if (node == null) {
            return List.of();
        }
        try {
            if (node.isTextual()) {
                return objectMapper.readValue(node.asText(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            }
            return objectMapper.convertValue(node,
                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (JsonProcessingException exception) {
            return List.of();
        } catch (IllegalArgumentException exception) {
            return List.of();
        }
    }

    private String findLastAssistantQuestion(List<InterviewMessage> messages, int questionNo) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            InterviewMessage m = messages.get(i);
            if ("assistant".equals(m.getRole()) && m.getQuestionNo() != null
                && m.getQuestionNo() == questionNo) {
                return m.getContent();
            }
        }
        return "未知问题";
    }

    private boolean isLastAssistantFollowUp(List<InterviewMessage> messages, int questionNo) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            InterviewMessage message = messages.get(i);
            if ("assistant".equals(message.getRole())
                && message.getQuestionNo() != null
                && message.getQuestionNo() == questionNo) {
                return "FOLLOW_UP".equals(message.getMessageType());
            }
        }
        return false;
    }

    private List<String> askedTopics(List<InterviewMessage> messages) {
        return messages.stream()
            .filter(message -> "assistant".equals(message.getRole()))
            .filter(message -> "QUESTION".equals(message.getMessageType()))
            .map(InterviewMessage::getContent)
            .map(this::topicSignature)
            .filter(topic -> topic != null && !topic.isBlank())
            .distinct()
            .toList();
    }

    private String topicSignature(String question) {
        if (question == null || question.isBlank()) {
            return "";
        }
        String normalized = question
            .replace("请", "")
            .replace("详细", "")
            .replace("简单", "")
            .replace("介绍一下", "")
            .replace("说明", "")
            .replace("解释", "")
            .replace("？", "")
            .replace("?", "")
            .trim();
        int end = Math.min(normalized.length(), 18);
        return normalized.substring(0, end);
    }

    @SuppressWarnings("unchecked")
    private List<String> extractExpectedPoints(List<InterviewMessage> messages, int questionNo) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            InterviewMessage m = messages.get(i);
            if ("assistant".equals(m.getRole()) && m.getQuestionNo() != null
                && m.getQuestionNo() == questionNo && m.getMetadata() != null) {
                try {
                    var node = m.getMetadata().get("expectedPoints");
                    if (node != null) {
                        return objectMapper.convertValue(node, objectMapper.getTypeFactory()
                            .constructCollectionType(List.class, String.class));
                    }
                } catch (Exception e) {
                    log.warn("Failed to extract expectedPoints from message {}", m.getId(), e);
                }
                break;
            }
        }
        return List.of();
    }

    private String mapTypeToCategory(String interviewType) {
        return switch (interviewType) {
            case "REDIS" -> "Redis";
            case "JVM" -> "JVM";
            case "JAVA_BASIC", "JUC" -> "Java";
            case "MYSQL" -> "MySQL";
            default -> interviewType;
        };
    }

    private com.fasterxml.jackson.databind.JsonNode toJsonArray(List<?> list) {
        return objectMapper.valueToTree(list);
    }

    private com.fasterxml.jackson.databind.JsonNode toJsonNode(Object obj) {
        return objectMapper.valueToTree(obj);
    }

    private com.fasterxml.jackson.databind.JsonNode expectedPointsToJson(List<String> points) {
        var node = objectMapper.createObjectNode();
        node.set("expectedPoints", objectMapper.valueToTree(points));
        return node;
    }

    public record AgentResponse(AnswerEvaluation evaluation, InterviewMessage nextMessage) {}
}
