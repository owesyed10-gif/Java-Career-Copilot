package com.example.careercopilot.agent;

import com.example.careercopilot.agent.tool.EvaluationTool;
import com.example.careercopilot.agent.tool.QuestionTool;
import com.example.careercopilot.agent.tool.RagSearchTool;
import com.example.careercopilot.agent.tool.ReportTool;
import com.example.careercopilot.interview.InterviewMessage;
import com.example.careercopilot.interview.InterviewPersistenceService;
import com.example.careercopilot.interview.InterviewSession;
import com.example.careercopilot.resume.ResumePersistenceService;
import com.example.careercopilot.resume.ResumeProject;
import com.example.careercopilot.sse.SseSessionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InterviewAgentResumeContextTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void projectDeepDiveFirstQuestionUsesResumeProjectQuestion() {
        InterviewPersistenceService persistence = mock(InterviewPersistenceService.class);
        ResumePersistenceService resumes = mock(ResumePersistenceService.class);
        SseSessionManager sse = mock(SseSessionManager.class);
        QuestionTool questions = mock(QuestionTool.class);

        ResumeProject project = new ResumeProject();
        project.setId(40L);
        project.setResumeId(9L);
        project.setName("库存扣减系统");
        project.setKeywords(objectMapper.valueToTree(List.of("库存", "Redis", "Kafka")));
        project.setRiskPoints(objectMapper.valueToTree(List.of("Redis 与 MySQL 一致性需要讲清楚")));
        project.setDeepDiveQuestions(objectMapper.valueToTree(List.of("Redis 预扣减成功但数据库扣减失败怎么办？")));
        when(resumes.findProjectsByResume(9L)).thenReturn(List.of(project));
        when(persistence.saveMessage(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
            InterviewMessage message = invocation.getArgument(0);
            message.setId(88L);
            return message;
        });

        InterviewAgent agent = new InterviewAgent(
            mock(RagSearchTool.class),
            questions,
            mock(EvaluationTool.class),
            mock(ReportTool.class),
            persistence,
            resumes,
            sse,
            objectMapper
        );
        InterviewSession session = new InterviewSession();
        session.setId(20L);
        session.setResumeId(9L);
        session.setInterviewType("PROJECT_DEEP_DIVE");
        session.setDifficulty("MIDDLE");
        session.setCurrentQuestionNo(0);
        session.setMaxQuestionCount(5);
        session.setStartedAt(LocalDateTime.now());

        InterviewMessage first = agent.generateFirstQuestion(session);

        assertEquals("Redis 预扣减成功但数据库扣减失败怎么办？", first.getContent());
        assertEquals(1, session.getCurrentQuestionNo());
        verify(sse).sendMessageDelta(20L, "Redis 预扣减成功但数据库扣减失败怎么办？");
    }
}
