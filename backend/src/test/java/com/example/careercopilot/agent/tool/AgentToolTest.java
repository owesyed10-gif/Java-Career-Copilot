package com.example.careercopilot.agent.tool;

import com.example.careercopilot.agent.llm.ChatLlmService;
import com.example.careercopilot.interview.AnswerEvaluation;
import com.example.careercopilot.interview.InterviewMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AgentToolTest {

    @Test
    void generatedQuestionCarriesRetrievedChunkCitations() {
        ChatLlmService llm = mock(ChatLlmService.class);
        when(llm.chatForJson(anyString(), anyString(), any()))
            .thenReturn(new QuestionTool.LlmQuestionResponse(
                "How does Redis prevent cache penetration?",
                List.of("cache null values", "Bloom filter")
            ));
        QuestionTool tool = new QuestionTool(llm);
        List<RagSearchTool.RagChunk> chunks = List.of(
            new RagSearchTool.RagChunk(11L, 3L, "Redis handbook", "Redis > Cache", "content", "Redis", "middle"),
            new RagSearchTool.RagChunk(12L, 3L, "Redis handbook", "Redis > Bloom filter", "content", "Redis", "middle")
        );

        QuestionTool.GeneratedQuestion result = tool.generateMainQuestion("REDIS", "MIDDLE", chunks);

        assertEquals(List.of(11L, 12L), result.citationChunkIds());
    }

    @Test
    void evaluationMapsStructuredLlmResult() {
        ChatLlmService llm = mock(ChatLlmService.class);
        when(llm.chatForJson(anyString(), anyString(), any()))
            .thenReturn(new EvaluationTool.LlmEvalResponse(
                78,
                List.of("Bloom filter"),
                List.of("cache null values"),
                List.of(),
                "Explain the trade-offs.",
                true,
                "When would a Bloom filter be unsuitable?"
            ));

        EvaluationTool.EvaluationResult result = new EvaluationTool(llm).evaluate(
            "How does Redis prevent cache penetration?",
            "Use a Bloom filter.",
            List.of("Bloom filter", "cache null values"),
            List.of()
        );

        assertEquals(78, result.score());
        assertEquals("good", result.level());
        assertTrue(result.followUpNeeded());
        assertEquals("When would a Bloom filter be unsuitable?", result.followUpQuestion());
    }

    @Test
    void reportExposesRecommendedTopicsFromWeaknesses() {
        ObjectMapper objectMapper = new ObjectMapper();
        AnswerEvaluation evaluation = new AnswerEvaluation();
        evaluation.setScore(45);
        evaluation.setMissingPoints(objectMapper.valueToTree(List.of("JVM GC", "ThreadLocal leaks")));
        evaluation.setSuggestion("Review JVM memory management.");

        ReportTool.ReportData report = new ReportTool(objectMapper, null)
            .generate(1L, List.of(), List.of(evaluation));

        assertEquals(List.of("JVM GC", "ThreadLocal leaks"), report.recommendedTopics());
    }

    @Test
    void reportAggregatesModuleScoresAndMediumScoreWeaknessesFromQuestionReviews() {
        ObjectMapper objectMapper = new ObjectMapper();
        InterviewMessage redisQuestion = message(10L, "assistant", "Redis 缓存击穿怎么解决？");
        InterviewMessage redisAnswer = message(11L, "user", "用互斥锁。");
        InterviewMessage jvmQuestion = message(12L, "assistant", "JVM GC 日志如何分析？");
        InterviewMessage jvmAnswer = message(13L, "user", "看停顿时间。");

        AnswerEvaluation redisEval = evaluation(11L, 72,
            List.of("互斥锁"), List.of("逻辑过期", "热点 key 保护"), "补充缓存击穿的多种方案。", objectMapper);
        AnswerEvaluation jvmEval = evaluation(13L, 45,
            List.of("停顿时间"), List.of("GC Roots", "内存分代"), "需要系统学习 GC 日志分析。", objectMapper);

        ReportTool.ReportData report = new ReportTool(objectMapper, null).generate(
            1L,
            List.of(redisQuestion, redisAnswer, jvmQuestion, jvmAnswer),
            List.of(redisEval, jvmEval)
        );

        assertEquals(59, report.totalScore());
        assertEquals(72, report.moduleScores().get("Redis"));
        assertEquals(45, report.moduleScores().get("JVM"));
        assertEquals(List.of("逻辑过期", "热点 key 保护", "GC Roots", "内存分代"), report.weaknessPoints());
        assertEquals("Redis 缓存击穿怎么解决？", report.questionReviews().get(0).question());
        assertEquals("JVM GC 日志如何分析？", report.questionReviews().get(1).question());
        assertTrue(report.summary().contains("2 道题"));
    }

    private InterviewMessage message(Long id, String role, String content) {
        InterviewMessage message = new InterviewMessage();
        message.setId(id);
        message.setRole(role);
        message.setContent(content);
        return message;
    }

    private AnswerEvaluation evaluation(Long messageId, int score, List<String> hitPoints,
                                        List<String> missingPoints, String suggestion,
                                        ObjectMapper objectMapper) {
        AnswerEvaluation evaluation = new AnswerEvaluation();
        evaluation.setMessageId(messageId);
        evaluation.setQuestionNo(1);
        evaluation.setScore(score);
        evaluation.setHitPoints(objectMapper.valueToTree(hitPoints));
        evaluation.setMissingPoints(objectMapper.valueToTree(missingPoints));
        evaluation.setWrongPoints(objectMapper.valueToTree(List.of()));
        evaluation.setSuggestion(suggestion);
        evaluation.setFollowUpNeeded(score < 80);
        return evaluation;
    }
}
