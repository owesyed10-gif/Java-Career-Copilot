package com.example.careercopilot.agent.tool;

import com.example.careercopilot.agent.llm.ChatLlmService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class EvaluationTool {

    private static final Logger log = LoggerFactory.getLogger(EvaluationTool.class);

    private final ChatLlmService llmService;

    public EvaluationTool(@Autowired(required = false) ChatLlmService llmService) {
        this.llmService = llmService;
    }

    public record EvaluationResult(int score, String level, List<String> hitPoints,
                                   List<String> missingPoints, List<String> wrongPoints,
                                   String suggestion, boolean followUpNeeded, String followUpQuestion) {}

        record LlmEvalResponse(int score, List<String> hitPoints, List<String> missingPoints,
                                List<String> wrongPoints, String suggestion, boolean followUpNeeded,
                                String followUpQuestion) {}

        private static String getLevel(int score) {
            return score >= 80 ? "excellent" : score >= 60 ? "good" : score >= 40 ? "fair" : "weak";
        }

        public EvaluationResult evaluate(String question, String userAnswer, List<String> expectedPoints,
                                      List<RagSearchTool.RagChunk> ragChunks) {
        if (llmService != null) {
            try {
                String rf = buildRagContext(ragChunks);
                String systemPrompt = """
                    你是一位资深面试评估专家。请根据题目、候选人的回答和期望要点，进行专业评估。
                    返回JSON：{"score":0-100,"hitPoints":["命中的要点"],"missingPoints":["遗漏的要点"],
                    "wrongPoints":["错误的回答"],"suggestion":"改进建议","followUpNeeded":true/false,
                    "followUpQuestion":"追问问题（如果需要追问的话）"}
                    评分标准：准确性35%、完整性25%、深度20%、项目结合15%、表达结构5%。""";
                String userPrompt = "题目：" + question
                    + "\n候选人回答：" + (userAnswer != null ? userAnswer : "")
                    + "\n期望要点：" + String.join("、", expectedPoints)
                    + (rf.isEmpty() ? "" : "\n参考答案知识：\n" + rf);
                LlmEvalResponse resp = llmService.chatForJson(systemPrompt, userPrompt, LlmEvalResponse.class);
                return new EvaluationResult(resp.score(), getLevel(resp.score()), resp.hitPoints(),
                    resp.missingPoints(), resp.wrongPoints(), resp.suggestion(),
                    resp.followUpNeeded(), resp.followUpQuestion());
            } catch (Exception e) {
                log.warn("LLM evaluation failed, falling back to keyword matching", e);
            }
        }

        List<String> hitPoints = new ArrayList<>();
        List<String> missingPoints = new ArrayList<>();
        for (String point : expectedPoints) {
            if (containsPoint(userAnswer, point)) {
                hitPoints.add(point);
            } else {
                missingPoints.add(point);
            }
        }

        int totalPoints = expectedPoints.size();
        int hitCount = hitPoints.size();
        int score = totalPoints > 0 ? (int) Math.round((double) hitCount / totalPoints * 100) : 50;
        score = Math.max(20, Math.min(95, score));

        String level = score >= 80 ? "excellent" : score >= 60 ? "good" : score >= 40 ? "fair" : "weak";
        String suggestion = buildSuggestion(score, hitPoints, missingPoints, userAnswer);
        boolean followUpNeeded = !missingPoints.isEmpty() && score < 85;
        String followUpQuestion = followUpNeeded ? buildFollowUp(missingPoints, hitPoints) : null;

        return new EvaluationResult(score, level, hitPoints, missingPoints, List.of(),
            suggestion, followUpNeeded, followUpQuestion);
    }

    private String buildRagContext(List<RagSearchTool.RagChunk> chunks) {
        if (chunks.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(5, chunks.size()); i++) {
            RagSearchTool.RagChunk c = chunks.get(i);
            sb.append("- [").append(c.titlePath()).append("] ").append(c.content()).append("\n");
        }
        return sb.toString();
    }

    private boolean containsPoint(String answer, String point) {
        if (answer == null || point == null) return false;
        String lower = answer.toLowerCase();
        for (String keyword : extractKeywords(point)) {
            if (lower.contains(keyword.toLowerCase())) return true;
        }
        return false;
    }

    private List<String> extractKeywords(String point) {
        List<String> keywords = new ArrayList<>();
        keywords.add(point);
        if (point.contains("；")) {
            keywords.addAll(Arrays.asList(point.split("；")));
        }
        return keywords;
    }

    private String buildSuggestion(int score, List<String> hitPoints, List<String> missingPoints, String userAnswer) {
        StringBuilder sb = new StringBuilder();
        if (score >= 80) sb.append("回答较为全面，涵盖了核心要点。");
        else if (score >= 60) sb.append("回答部分正确，但覆盖面不够完整。");
        else if (score >= 40) sb.append("回答偏基础，缺乏深度和细节。");
        else sb.append("回答不够准确，建议重新学习相关知识点。");
        if (!missingPoints.isEmpty())
            sb.append(" 建议补充：").append(String.join("、", missingPoints.subList(0, Math.min(3, missingPoints.size()))));
        if (userAnswer != null && userAnswer.length() < 30)
            sb.append(" 回答过于简短，请尝试展开描述。");
        return sb.toString();
    }

    private String buildFollowUp(List<String> missingPoints, List<String> hitPoints) {
        if (!missingPoints.isEmpty()) return "能详细说说" + missingPoints.get(0) + "吗？";
        return "还有其他相关的要点需要补充吗？";
    }
}
