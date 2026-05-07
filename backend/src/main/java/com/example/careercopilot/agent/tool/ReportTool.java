package com.example.careercopilot.agent.tool;

import com.example.careercopilot.agent.llm.ChatLlmService;
import com.example.careercopilot.interview.AnswerEvaluation;
import com.example.careercopilot.interview.InterviewMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Component
public class ReportTool {

    private static final Logger log = LoggerFactory.getLogger(ReportTool.class);

    private final ObjectMapper objectMapper;
    private final ChatLlmService llmService;

    public ReportTool(ObjectMapper objectMapper,
                      @Autowired(required = false) ChatLlmService llmService) {
        this.objectMapper = objectMapper;
        this.llmService = llmService;
    }

    public record ReportData(int totalScore, String summary, Map<String, Integer> moduleScores,
                              List<String> weaknessPoints, List<QuestionReview> questionReviews,
                              List<String> recommendedTopics) {}

    public record QuestionReview(String question, int score, String suggestion) {}

    record LlmReportResponse(String summary, List<String> weaknessPoints,
                             List<String> recommendedTopics) {}

    public ReportData generate(Long sessionId, List<InterviewMessage> messages,
                                List<AnswerEvaluation> evaluations) {
        int totalScore = evaluations.isEmpty() ? 0 :
            (int) Math.round(evaluations.stream()
                .map(e -> e.getScore() != null ? e.getScore() : 0)
                .mapToInt(Integer::intValue)
                .average().orElse(0));

        MessagePairs pairs = pairQuestionsAndAnswers(messages, evaluations);

        LinkedHashSet<String> weaknessPoints = new LinkedHashSet<>();
        for (AnswerEvaluation eval : evaluations) {
            if (eval.getScore() != null && eval.getScore() < 80) {
                List<String> missing = jsonToList(eval.getMissingPoints());
                List<String> wrong = jsonToList(eval.getWrongPoints());
                weaknessPoints.addAll(missing.stream().limit(3).toList());
                weaknessPoints.addAll(wrong.stream().limit(2).toList());
            }
        }

        List<QuestionReview> reviews = new ArrayList<>();
        Map<String, List<Integer>> scoresByModule = new LinkedHashMap<>();
        for (AnswerEvaluation eval : evaluations) {
            String question = pairs.findQuestion(eval.getMessageId());
            int score = eval.getScore() != null ? eval.getScore() : 0;
            scoresByModule.computeIfAbsent(inferModule(question), ignored -> new ArrayList<>()).add(score);
            reviews.add(new QuestionReview(question != null ? question : "未知问题",
                score,
                eval.getSuggestion() != null ? eval.getSuggestion() : ""));
        }

        List<String> weaknessList = weaknessPoints.stream().limit(8).toList();
        String summary = buildSummary(totalScore, weaknessList, evaluations.size());
        List<String> recommendedTopics = new ArrayList<>();
        if (llmService != null && !evaluations.isEmpty()) {
            try {
                String evalSummary = buildEvalSummary(reviews);
                String systemPrompt = """
                    你是面试评估总结专家。根据面试表现数据生成综合评估报告。
                    返回JSON：{"summary":"综合评估总结","weaknessPoints":["薄弱点1","薄弱点2"],
                    "recommendedTopics":["建议学习主题1","建议学习主题2"]}""";
                String userPrompt = "总分：" + totalScore
                    + "\n各题表现：\n" + evalSummary
                    + "\n当前薄弱点：" + String.join("、", weaknessList);
                LlmReportResponse resp = llmService.chatForJson(systemPrompt, userPrompt, LlmReportResponse.class);
                summary = resp.summary();
                if (resp.weaknessPoints() != null && !resp.weaknessPoints().isEmpty()) {
                    weaknessList = resp.weaknessPoints();
                }
                if (resp.recommendedTopics() != null && !resp.recommendedTopics().isEmpty()) {
                    recommendedTopics = resp.recommendedTopics();
                }
            } catch (Exception e) {
                log.warn("LLM report generation failed, using template", e);
            }
        }

        Map<String, Integer> moduleScores = moduleScores(scoresByModule, totalScore, evaluations.isEmpty());

        if (recommendedTopics.isEmpty()) {
            recommendedTopics = weaknessList.stream().distinct().limit(5).toList();
        }
        return new ReportData(
            totalScore, summary, moduleScores, weaknessList, reviews, recommendedTopics
        );
    }

    private Map<String, Integer> moduleScores(Map<String, List<Integer>> scoresByModule,
                                              int totalScore,
                                              boolean emptyEvaluations) {
        Map<String, Integer> moduleScores = new LinkedHashMap<>();
        for (Map.Entry<String, List<Integer>> entry : scoresByModule.entrySet()) {
            int score = (int) Math.round(entry.getValue().stream()
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0));
            moduleScores.put(entry.getKey(), score);
        }
        if (moduleScores.isEmpty()) {
            moduleScores.put(emptyEvaluations ? "未评估" : "综合评估", totalScore);
        }
        return moduleScores;
    }

    private String inferModule(String question) {
        if (question == null) {
            return "综合评估";
        }
        String text = question.toLowerCase();
        if (text.contains("redis") || question.contains("缓存")) return "Redis";
        if (text.contains("jvm") || text.contains("gc") || question.contains("类加载") || question.contains("内存")) return "JVM";
        if (text.contains("mysql") || question.contains("索引") || question.contains("事务") || question.contains("SQL")) return "MySQL";
        if (text.contains("kafka") || text.contains("mq") || question.contains("消息")) return "MQ";
        if (question.contains("线程") || question.contains("并发") || question.contains("锁")) return "并发";
        if (question.contains("项目") || question.contains("业务") || question.contains("职责")) return "项目";
        return "Java基础";
    }

    private String buildEvalSummary(List<QuestionReview> reviews) {
        StringBuilder sb = new StringBuilder();
        for (QuestionReview r : reviews) {
            sb.append("- 题目：").append(r.question())
                .append(" 得分：").append(r.score())
                .append(" 建议：").append(r.suggestion()).append("\n");
        }
        return sb.toString();
    }

    public ObjectNode buildReportJson(ReportData data) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("totalScore", data.totalScore());
        root.put("summary", data.summary());
        ObjectNode modules = objectMapper.createObjectNode();
        data.moduleScores().forEach(modules::put);
        root.set("moduleScores", modules);
        ArrayNode weaknesses = objectMapper.createArrayNode();
        data.weaknessPoints().forEach(weaknesses::add);
        root.set("weaknessPoints", weaknesses);
        ArrayNode reviews = objectMapper.createArrayNode();
        for (QuestionReview r : data.questionReviews()) {
            ObjectNode item = objectMapper.createObjectNode();
            item.put("question", r.question());
            item.put("score", r.score());
            item.put("suggestion", r.suggestion());
            reviews.add(item);
        }
        root.set("questionReviews", reviews);
        ArrayNode topics = objectMapper.createArrayNode();
        data.recommendedTopics().forEach(topics::add);
        root.set("recommendedTopics", topics);
        return root;
    }

    private MessagePairs pairQuestionsAndAnswers(List<InterviewMessage> messages, List<AnswerEvaluation> evaluations) {
        return new MessagePairs(messages, evaluations);
    }

    private String buildSummary(int score, List<String> weaknesses, int questionCount) {
        if (questionCount == 0) return "暂无面试数据。";
        String prefix = "本次共完成 " + questionCount + " 道题，综合得分 " + score + "。";
        if (score >= 80) return prefix + "整体达到优秀水平，基础知识扎实。";
        if (score >= 60) return prefix + "整体达到中级水平，但部分领域深度不足。";
        if (!weaknesses.isEmpty()) return prefix + "需要重点加强：" + String.join("、", weaknesses) + " 等领域的学习。";
        return prefix + "请继续加强练习。";
    }

    private List<String> jsonToList(com.fasterxml.jackson.databind.JsonNode node) {
        if (node == null || !node.isArray()) return List.of();
        try {
            return objectMapper.convertValue(node, objectMapper.getTypeFactory()
                .constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            log.debug("Failed to convert JSON node to list", e);
            return List.of();
        }
    }

    private static class MessagePairs {
        private final Map<Long, String> answerQuestionMap = new HashMap<>();

        MessagePairs(List<InterviewMessage> messages, List<AnswerEvaluation> evaluations) {
            List<Long> evalMsgIds = evaluations.stream().map(AnswerEvaluation::getMessageId).toList();
            String lastQuestion = null;
            for (InterviewMessage msg : messages) {
                if ("assistant".equals(msg.getRole())) {
                    lastQuestion = msg.getContent();
                } else if ("user".equals(msg.getRole()) && evalMsgIds.contains(msg.getId()) && lastQuestion != null) {
                    answerQuestionMap.put(msg.getId(), lastQuestion);
                }
            }
        }

        String findQuestion(Long messageId) {
            return answerQuestionMap.getOrDefault(messageId, "未知问题");
        }
    }
}
