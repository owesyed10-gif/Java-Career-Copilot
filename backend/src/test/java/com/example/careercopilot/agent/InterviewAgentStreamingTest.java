package com.example.careercopilot.agent;

import com.example.careercopilot.agent.tool.EvaluationTool;
import com.example.careercopilot.agent.tool.QuestionTool;
import com.example.careercopilot.agent.tool.RagSearchTool;
import com.example.careercopilot.agent.tool.ReportTool;
import com.example.careercopilot.interview.InterviewMessage;
import com.example.careercopilot.interview.InterviewPersistenceService;
import com.example.careercopilot.interview.InterviewSession;
import com.example.careercopilot.resume.ResumePersistenceService;
import com.example.careercopilot.sse.SseSessionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InterviewAgentStreamingTest {

    @Test
    void forwardsFollowUpProviderDeltasBeforeMessageDone() {
        RagSearchTool rag = mock(RagSearchTool.class);
        QuestionTool questions = mock(QuestionTool.class);
        EvaluationTool evaluations = mock(EvaluationTool.class);
        ReportTool reports = mock(ReportTool.class);
        InterviewPersistenceService persistence = mock(InterviewPersistenceService.class);
        SseSessionManager sse = mock(SseSessionManager.class);
        InterviewAgent agent = new InterviewAgent(
            rag, questions, evaluations, reports, persistence,
            mock(ResumePersistenceService.class), sse, new ObjectMapper());

        InterviewSession session = new InterviewSession();
        session.setId(10L);
        session.setInterviewType("JAVA_BASIC");
        session.setDifficulty("MIDDLE");
        session.setCurrentQuestionNo(1);
        session.setMaxQuestionCount(5);
        InterviewMessage question = message(68L, "assistant", "QUESTION", "HashMap 原理？", 1);
        InterviewMessage answer = message(69L, "user", "ANSWER", "hashCode 定位桶", 1);

        when(persistence.findMessages(10L)).thenReturn(List.of(question, answer));
        when(rag.search(anyString(), anyString(), anyInt())).thenReturn(List.of());
        when(evaluations.evaluate(anyString(), anyString(), anyList(), anyList()))
            .thenReturn(new EvaluationTool.EvaluationResult(
                70, "MIDDLE", List.of("hashCode"), List.of("哈希冲突"), List.of(),
                "补充冲突处理", true, "旧的非流式追问"));
        when(questions.generateFollowUpStreaming(anyString(), anyList(), any())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            Consumer<String> callback = invocation.getArgument(2);
            callback.accept("请解释");
            callback.accept("哈希冲突");
            return new QuestionTool.GeneratedQuestion("请解释哈希冲突", List.of("哈希冲突"));
        });
        when(persistence.saveMessage(any())).thenAnswer(invocation -> {
            InterviewMessage saved = invocation.getArgument(0);
            saved.setId(70L);
            return saved;
        });

        agent.processAnswer(session, answer);

        var order = inOrder(sse);
        order.verify(sse).sendMessageDelta(10L, "请解释");
        order.verify(sse).sendMessageDelta(10L, "哈希冲突");
        order.verify(sse).sendMessageDone(10L, 70L, "assistant");
        order.verify(sse).sendDone(10L);
    }

    private InterviewMessage message(Long id, String role, String type, String content, int questionNo) {
        InterviewMessage message = new InterviewMessage();
        message.setId(id);
        message.setSessionId(10L);
        message.setRole(role);
        message.setMessageType(type);
        message.setContent(content);
        message.setQuestionNo(questionNo);
        return message;
    }
}
