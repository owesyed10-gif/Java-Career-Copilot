package com.example.careercopilot.learning;

import com.example.careercopilot.agent.tool.LearningPlanTool;
import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.auth.AuthenticatedUser;
import com.example.careercopilot.interview.InterviewPersistenceService;
import com.example.careercopilot.interview.InterviewReport;
import com.example.careercopilot.interview.InterviewSession;
import com.example.careercopilot.learning.dto.request.GenerateLearningPlanRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LearningPlanServiceTest {

    @Test
    void passesReportWeaknessesToLearningPlanTool() {
        ObjectMapper objectMapper = new ObjectMapper();
        InterviewPersistenceService interviewPersistence = mock(InterviewPersistenceService.class);
        LearningPlanTool tool = mock(LearningPlanTool.class);
        LearningPlanPersistenceService persistence = mock(LearningPlanPersistenceService.class);
        LearningPlanMapper mapper = mock(LearningPlanMapper.class);
        AuthService authService = mock(AuthService.class);
        InterviewReport report = new InterviewReport();
        report.setId(20L);
        report.setSessionId(30L);
        report.setWeaknessPoints(objectMapper.valueToTree(List.of("JVM GC", "ThreadLocal")));
        InterviewSession session = new InterviewSession();
        session.setId(30L);
        session.setUserId(1L);
        when(interviewPersistence.findReportById(20L)).thenReturn(Optional.of(report));
        when(interviewPersistence.findSession(30L)).thenReturn(Optional.of(session));
        when(tool.generate("SEVEN_DAYS", List.of("JVM GC", "ThreadLocal")))
            .thenReturn(objectMapper.valueToTree(java.util.Map.of("days", List.of())));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        when(persistence.save(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArgument(0));

        LearningPlanService service = new LearningPlanService(
            persistence, mapper, interviewPersistence, tool, objectMapper, authService
        );

        service.generate(new GenerateLearningPlanRequest(20L, "SEVEN_DAYS"));

        verify(tool).generate("SEVEN_DAYS", List.of("JVM GC", "ThreadLocal"));
    }

    @Test
    void fallsBackToReportRecommendedTopicsWhenWeaknessesAreEmpty() {
        ObjectMapper objectMapper = new ObjectMapper();
        InterviewPersistenceService interviewPersistence = mock(InterviewPersistenceService.class);
        LearningPlanTool tool = mock(LearningPlanTool.class);
        LearningPlanPersistenceService persistence = mock(LearningPlanPersistenceService.class);
        LearningPlanMapper mapper = mock(LearningPlanMapper.class);
        AuthService authService = mock(AuthService.class);
        InterviewReport report = new InterviewReport();
        report.setId(21L);
        report.setSessionId(31L);
        report.setWeaknessPoints(objectMapper.valueToTree(List.of()));
        report.setReportJson(objectMapper.valueToTree(java.util.Map.of(
            "recommendedTopics", List.of("Redis 缓存击穿", "GC 日志分析")
        )));
        InterviewSession session = new InterviewSession();
        session.setId(31L);
        session.setUserId(1L);
        when(interviewPersistence.findReportById(21L)).thenReturn(Optional.of(report));
        when(interviewPersistence.findSession(31L)).thenReturn(Optional.of(session));
        when(tool.generate("SEVEN_DAYS", List.of("Redis 缓存击穿", "GC 日志分析")))
            .thenReturn(objectMapper.valueToTree(java.util.Map.of("days", List.of())));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        when(persistence.save(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArgument(0));

        LearningPlanService service = new LearningPlanService(
            persistence, mapper, interviewPersistence, tool, objectMapper, authService
        );

        service.generate(new GenerateLearningPlanRequest(21L, "SEVEN_DAYS"));

        verify(tool).generate("SEVEN_DAYS", List.of("Redis 缓存击穿", "GC 日志分析"));
    }
    @Test
    void generateRejectsReportOwnedByAnotherUser() {
        ObjectMapper objectMapper = new ObjectMapper();
        InterviewPersistenceService interviewPersistence = mock(InterviewPersistenceService.class);
        LearningPlanTool tool = mock(LearningPlanTool.class);
        AuthService authService = mock(AuthService.class);
        InterviewReport report = new InterviewReport();
        report.setId(22L);
        report.setSessionId(32L);
        InterviewSession session = new InterviewSession();
        session.setId(32L);
        session.setUserId(2L);
        when(interviewPersistence.findReportById(22L)).thenReturn(Optional.of(report));
        when(interviewPersistence.findSession(32L)).thenReturn(Optional.of(session));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));

        LearningPlanService service = new LearningPlanService(
            mock(LearningPlanPersistenceService.class),
            mock(LearningPlanMapper.class),
            interviewPersistence,
            tool,
            objectMapper,
            authService
        );

        assertThrows(ResponseStatusException.class,
            () -> service.generate(new GenerateLearningPlanRequest(22L, "SEVEN_DAYS")));
        verify(tool, never()).generate(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void completeTaskRejectsPlanOwnedByAnotherUser() {
        LearningPlanPersistenceService persistence = mock(LearningPlanPersistenceService.class);
        AuthService authService = mock(AuthService.class);
        LearningPlan plan = new LearningPlan();
        plan.setId(7L);
        plan.setUserId(2L);
        when(persistence.findById(7L)).thenReturn(Optional.of(plan));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));

        LearningPlanService service = new LearningPlanService(
            persistence,
            mock(LearningPlanMapper.class),
            mock(InterviewPersistenceService.class),
            mock(LearningPlanTool.class),
            new ObjectMapper(),
            authService
        );

        assertThrows(ResponseStatusException.class, () -> service.completeTask(7L, "task-1"));
        verify(persistence, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
