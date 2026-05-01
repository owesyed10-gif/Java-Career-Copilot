package com.example.careercopilot.interview;

import com.example.careercopilot.agent.InterviewAgent;
import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.interview.dto.request.AnswerRequest;
import com.example.careercopilot.interview.dto.request.CreateInterviewRequest;
import com.example.careercopilot.interview.dto.response.AnswerResponse;
import com.example.careercopilot.interview.dto.response.EvaluationResponse;
import com.example.careercopilot.interview.dto.response.FinishResponse;
import com.example.careercopilot.interview.dto.response.InterviewReportResponse;
import com.example.careercopilot.interview.dto.response.InterviewSessionResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class InterviewService {

    private static final Logger log = LoggerFactory.getLogger(InterviewService.class);

    private final InterviewPersistenceService persistence;
    private final InterviewMapper mapper;
    private final InterviewAgent agent;
    private final ObjectMapper objectMapper;
    private final AuthService authService;

    public InterviewService(InterviewPersistenceService persistence, InterviewMapper mapper,
                            InterviewAgent agent, ObjectMapper objectMapper, AuthService authService) {
        this.persistence = persistence;
        this.mapper = mapper;
        this.agent = agent;
        this.objectMapper = objectMapper;
        this.authService = authService;
    }

    public InterviewSessionResponse createInterview(CreateInterviewRequest request) {
        InterviewSession session = new InterviewSession();
        session.setUserId(authService.currentUser().userId());
        session.setResumeId(request.resumeId());
        session.setTitle(titleFor(request.interviewType()));
        session.setInterviewType(request.interviewType());
        session.setDifficulty(request.difficulty());
        session.setMaxQuestionCount(request.maxQuestionCount() != null ? request.maxQuestionCount() : 10);
        session.setCurrentQuestionNo(0);
        session.setStatus("RUNNING");
        session.setCurrentState("INIT");
        session.setStartedAt(LocalDateTime.now());
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());

        InterviewSession saved = persistence.saveSession(session);

        try {
            InterviewMessage firstQuestion = agent.generateFirstQuestion(saved);
            return mapper.toSessionResponse(saved, List.of(firstQuestion));
        } catch (Exception e) {
            log.error("Agent failed to generate first question", e);
            return mapper.toSessionResponse(saved, List.of());
        }
    }

    public InterviewSessionResponse getInterview(long sessionId) {
        InterviewSession session = requireOwnedSession(sessionId);
        List<InterviewMessage> messages = persistence.findMessages(sessionId);
        return mapper.toSessionResponse(session, messages);
    }

    public AnswerResponse answer(long sessionId, AnswerRequest request) {
        InterviewSession session = requireOwnedSession(sessionId);

        InterviewMessage userMessage = new InterviewMessage();
        userMessage.setSessionId(sessionId);
        userMessage.setRole("user");
        userMessage.setMessageType("ANSWER");
        userMessage.setContent(request.content());
        userMessage.setQuestionNo(session.getCurrentQuestionNo());
        userMessage.setCreatedAt(LocalDateTime.now());
        InterviewMessage savedUserMsg = persistence.saveMessage(userMessage);

        agent.processAnswer(session, savedUserMsg);

        return new AnswerResponse(true,
            "/api/interviews/" + sessionId + "/stream",
            savedUserMsg.getId());
    }

    public EvaluationResponse latestEvaluation(long sessionId) {
        requireOwnedSession(sessionId);

        List<AnswerEvaluation> evaluations = persistence.findEvaluations(sessionId);
        if (evaluations.isEmpty()) {
            return new EvaluationResponse(
                null,
                List.of(),
                List.of(),
                List.of(),
                "请先回答问题后再查看评价",
                false,
                null
            );
        }
        return mapper.toEvaluationResponse(evaluations.get(evaluations.size() - 1));
    }

    public FinishResponse finish(long sessionId) {
        InterviewSession session = requireOwnedSession(sessionId);

        session.setStatus("SUMMARY");
        session.setCurrentState("SUMMARY");
        session.setUpdatedAt(LocalDateTime.now());
        persistence.saveSession(session);

        return new FinishResponse(sessionId, "SUMMARY",
            "/api/interviews/" + sessionId + "/report/stream");
    }

    public InterviewReportResponse report(long sessionId) {
        requireOwnedSession(sessionId);
        try {
            InterviewReport report = persistence.findReport(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "面试报告不存在"));
            return mapper.toReportResponse(report);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to get report for session {}", sessionId, e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    public InterviewReportResponse generateReport(long sessionId) {
        InterviewSession session = requireOwnedSession(sessionId);
        InterviewReport report = persistence.findReport(sessionId).orElse(null);
        if (report == null) {
            try {
                report = agent.generateReport(session);
            } catch (Exception exception) {
                log.error("Agent failed to generate report", exception);
                createFallbackReport(session);
                report = persistence.findReport(sessionId)
                    .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "面试报告生成失败"));
            }
        }
        return mapper.toReportResponse(report);
    }

    private InterviewSession requireOwnedSession(long sessionId) {
        InterviewSession session = persistence.findSession(sessionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "面试会话不存在"));
        Long currentUserId = authService.currentUser().userId();
        if (!currentUserId.equals(session.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "面试会话不存在");
        }
        return session;
    }

    private String titleFor(String interviewType) {
        return switch (interviewType) {
            case "REDIS" -> "Redis 专项面试";
            case "JVM" -> "JVM 深化面试";
            case "PROJECT_DEEP_DIVE" -> "项目深挖面试";
            case "MYSQL" -> "MySQL 专项面试";
            case "JUC" -> "并发专项面试";
            default -> "Java 集合框架深化";
        };
    }

    private void createFallbackReport(InterviewSession session) {
        List<AnswerEvaluation> evaluations = persistence.findEvaluations(session.getId());
        int totalScore = evaluations.isEmpty()
            ? 0
            : (int) evaluations.stream()
                .map(e -> e.getScore() != null ? e.getScore() : 0)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0);

        InterviewReport report = new InterviewReport();
        report.setSessionId(session.getId());
        report.setTotalScore(totalScore);
        report.setSummary(evaluations.isEmpty()
            ? "面试已结束，暂无可汇总的答题评价。"
            : "面试已结束，系统已根据当前答题评价生成基础报告。");
        report.setModuleScores(objectMapper.valueToTree(Map.of("综合评价", totalScore)));
        report.setWeaknessPoints(objectMapper.valueToTree(List.of()));
        report.setQuestionReviews(objectMapper.valueToTree(List.of()));
        report.setReportJson(objectMapper.valueToTree(Map.of(
            "totalScore", totalScore,
            "summary", report.getSummary(),
            "moduleScores", Map.of("综合评价", totalScore),
            "weaknessPoints", List.of(),
            "questionReviews", List.of()
        )));
        report.setCreatedAt(LocalDateTime.now());
        persistence.saveReport(report);

        session.setTotalScore(totalScore);
        session.setCurrentState("FINISHED");
        session.setFinishedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        persistence.saveSession(session);
    }
}
