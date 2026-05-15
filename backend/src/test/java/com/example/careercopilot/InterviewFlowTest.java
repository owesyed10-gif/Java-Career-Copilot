package com.example.careercopilot;

import com.example.careercopilot.agent.InterviewAgent;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InterviewFlowTest {

    @Test
    void answeringFollowUpAdvancesToNextMainQuestion() {
        InterviewPersistenceService persistence = mock(InterviewPersistenceService.class);
        RagSearchTool rag = mock(RagSearchTool.class);
        QuestionTool questions = mock(QuestionTool.class);
        EvaluationTool evaluations = mock(EvaluationTool.class);
        when(rag.search(anyString(), anyString(), anyInt())).thenReturn(List.of());
        when(evaluations.evaluate(anyString(), anyString(), any(), any()))
            .thenReturn(new EvaluationTool.EvaluationResult(
                55, "fair", List.of(), List.of("consistency"), List.of(),
                "Explain consistency.", true, "How is consistency guaranteed?"
            ));
        when(questions.generateMainQuestionStreaming(anyString(), anyString(), any(), any(), any()))
            .thenReturn(new QuestionTool.GeneratedQuestion("Next main question", List.of("next")));
        when(persistence.saveMessage(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(persistence.saveEvaluation(any())).thenAnswer(invocation -> invocation.getArgument(0));

        InterviewSession session = new InterviewSession();
        session.setId(10L);
        session.setInterviewType("REDIS");
        session.setDifficulty("MIDDLE");
        session.setCurrentQuestionNo(1);
        session.setMaxQuestionCount(2);
        InterviewMessage mainQuestion = assistantMessage("Main question", "QUESTION", 1);
        InterviewMessage followUp = assistantMessage("How is consistency guaranteed?", "FOLLOW_UP", 1);
        when(persistence.findMessages(10L)).thenReturn(List.of(mainQuestion, followUp));

        SseSessionManager sse = mock(SseSessionManager.class);
        InterviewAgent agent = new InterviewAgent(
            rag, questions, evaluations, mock(ReportTool.class), persistence,
            mock(ResumePersistenceService.class),
            sse, new ObjectMapper()
        );
        InterviewMessage answer = new InterviewMessage();
        answer.setId(30L);
        answer.setContent("By transactions.");

        InterviewAgent.AgentResponse response = agent.processAnswer(session, answer);

        assertEquals(2, session.getCurrentQuestionNo());
        assertEquals("QUESTION", response.nextMessage().getMessageType());
        assertEquals("Next main question", response.nextMessage().getContent());
        verify(sse).sendMessageDone(10L, response.nextMessage().getId(), "assistant");
    }

    @Test
    void nextMainQuestionReceivesAlreadyAskedTopicsToAvoidRepeats() {
        InterviewPersistenceService persistence = mock(InterviewPersistenceService.class);
        RagSearchTool rag = mock(RagSearchTool.class);
        QuestionTool questions = mock(QuestionTool.class);
        EvaluationTool evaluations = mock(EvaluationTool.class);
        when(rag.search(anyString(), anyString(), anyInt())).thenReturn(List.of());
        when(evaluations.evaluate(anyString(), anyString(), any(), any()))
            .thenReturn(new EvaluationTool.EvaluationResult(
                90, "excellent", List.of("String"), List.of(), List.of(),
                "Good.", false, null
            ));
        when(questions.generateMainQuestionStreaming(anyString(), anyString(), any(), any(), any()))
            .thenReturn(new QuestionTool.GeneratedQuestion("Next Redis question", List.of("next")));
        when(persistence.saveMessage(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(persistence.saveEvaluation(any())).thenAnswer(invocation -> invocation.getArgument(0));

        InterviewSession session = new InterviewSession();
        session.setId(11L);
        session.setInterviewType("REDIS");
        session.setDifficulty("MIDDLE");
        session.setCurrentQuestionNo(1);
        session.setMaxQuestionCount(3);
        InterviewMessage firstQuestion = assistantMessage("Redis 有哪些常见的数据结构？各自适用于什么场景？", "QUESTION", 1);
        InterviewMessage answer = userAnswer(31L, "String Hash List", 1);
        when(persistence.findMessages(11L)).thenReturn(List.of(firstQuestion, answer));

        InterviewAgent agent = new InterviewAgent(
            rag, questions, evaluations, mock(ReportTool.class), persistence,
            mock(ResumePersistenceService.class), mock(SseSessionManager.class), new ObjectMapper()
        );

        agent.processAnswer(session, answer);

        verify(questions).generateMainQuestionStreaming(
            org.mockito.ArgumentMatchers.eq("REDIS"),
            org.mockito.ArgumentMatchers.eq("MIDDLE"),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.argThat(topics -> topics.contains("Redis 有哪些常见的数据结构")),
            org.mockito.ArgumentMatchers.any()
        );
    }

    private InterviewMessage assistantMessage(String content, String type, int questionNo) {
        InterviewMessage message = new InterviewMessage();
        message.setRole("assistant");
        message.setContent(content);
        message.setMessageType(type);
        message.setQuestionNo(questionNo);
        return message;
    }

    private InterviewMessage userAnswer(Long id, String content, int questionNo) {
        InterviewMessage message = new InterviewMessage();
        message.setId(id);
        message.setRole("user");
        message.setContent(content);
        message.setMessageType("ANSWER");
        message.setQuestionNo(questionNo);
        return message;
    }
}
