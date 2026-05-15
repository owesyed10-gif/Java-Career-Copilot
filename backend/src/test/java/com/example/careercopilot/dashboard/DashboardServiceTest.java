package com.example.careercopilot.dashboard;

import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.auth.AuthenticatedUser;
import com.example.careercopilot.dashboard.dto.response.DashboardSummaryResponse;
import com.example.careercopilot.interview.AnswerEvaluation;
import com.example.careercopilot.interview.InterviewMessage;
import com.example.careercopilot.interview.InterviewPersistenceService;
import com.example.careercopilot.interview.InterviewSession;
import com.example.careercopilot.learning.LearningPlan;
import com.example.careercopilot.learning.LearningPlanPersistenceService;
import com.example.careercopilot.user.UserProfile;
import com.example.careercopilot.user.UserProfilePersistenceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void summaryAggregatesInterviewAndLearningPlanDataForCurrentUser() {
        UserProfilePersistenceService users = mock(UserProfilePersistenceService.class);
        AuthService auth = mock(AuthService.class);
        InterviewPersistenceService interviews = mock(InterviewPersistenceService.class);
        LearningPlanPersistenceService learningPlans = mock(LearningPlanPersistenceService.class);

        UserProfile user = new UserProfile();
        user.setId(7L);
        user.setNickname("小鱼");
        when(auth.currentUser()).thenReturn(new AuthenticatedUser(7L, "xiaoyu", "小鱼"));
        when(users.findById(7L)).thenReturn(Optional.of(user));

        InterviewSession redis = session(100L, "Redis 专项面试", "REDIS", 80, LocalDateTime.now().minusDays(1), 40);
        InterviewSession jvm = session(101L, "JVM 深化面试", "JVM", 60, LocalDateTime.now(), 30);
        InterviewSession running = session(102L, "Java 基础面试", "JAVA_BASIC", null, LocalDateTime.now().minusDays(2), 15);
        when(interviews.findSessionsByUser(7L)).thenReturn(List.of(redis, jvm, running));
        when(interviews.findMessages(100L)).thenReturn(List.of(answer(100L, LocalDate.now().atTime(10, 0))));
        when(interviews.findMessages(101L)).thenReturn(List.of(
            answer(101L, LocalDate.now().atTime(11, 0)),
            answer(101L, LocalDate.now().minusDays(1).atTime(11, 0))
        ));
        when(interviews.findMessages(102L)).thenReturn(List.of());
        when(interviews.findEvaluations(100L)).thenReturn(List.of(evaluation(100L, 80)));
        when(interviews.findEvaluations(101L)).thenReturn(List.of(evaluation(101L, 60)));
        when(interviews.findEvaluations(102L)).thenReturn(List.of());

        LearningPlan plan = new LearningPlan();
        plan.setId(20L);
        plan.setUserId(7L);
        plan.setTitle("JVM 学习计划");
        plan.setPlanType("SEVEN_DAYS");
        plan.setDays(7);
        plan.setStatus("ACTIVE");
        plan.setPlanJson(objectMapper.valueToTree(Map.of("days", List.of(
            Map.of("day", 1, "topic", "JVM 内存模型", "tasks", List.of("阅读知识库材料", "完成专项面试"), "status", "TODO"),
            Map.of("day", 2, "topic", "GC 日志分析", "tasks", List.of("整理回答框架"), "status", "DONE")
        ))));
        when(learningPlans.findByUser(7L)).thenReturn(List.of(plan));

        DashboardService service = new DashboardService(users, auth, interviews, learningPlans, objectMapper);

        DashboardSummaryResponse response = service.summary();

        assertEquals("小鱼", response.greetingName());
        assertEquals("70", response.stats().get(0).value());
        assertEquals("3", response.stats().get(1).value());
        assertEquals("2", response.stats().get(2).value());
        assertEquals("JVM 深化面试", response.latestTraining().title());
        assertEquals(60, response.latestTraining().score());
        assertEquals(30, response.latestTraining().durationMinutes());
        assertEquals(60, response.abilityData().stream()
            .filter(item -> item.subject().equals("JVM"))
            .findFirst()
            .orElseThrow()
            .score());
        assertEquals("JVM 内存模型", response.todayTasks().get(0).title());
        assertEquals("阅读知识库材料", response.todayTasks().get(0).id());
        assertEquals("JVM 专项训练", response.recommendedTrainings().get(0).title());
    }

    private InterviewSession session(Long id, String title, String type, Integer score,
                                     LocalDateTime startedAt, int durationMinutes) {
        InterviewSession session = new InterviewSession();
        session.setId(id);
        session.setUserId(7L);
        session.setTitle(title);
        session.setInterviewType(type);
        session.setDifficulty("MIDDLE");
        session.setStatus(score == null ? "RUNNING" : "FINISHED");
        session.setCurrentState(score == null ? "QUESTIONING" : "FINISHED");
        session.setCurrentQuestionNo(1);
        session.setMaxQuestionCount(5);
        session.setTotalScore(score);
        session.setStartedAt(startedAt);
        session.setFinishedAt(startedAt.plusMinutes(durationMinutes));
        session.setCreatedAt(startedAt);
        session.setUpdatedAt(startedAt.plusMinutes(durationMinutes));
        return session;
    }

    private InterviewMessage answer(Long sessionId, LocalDateTime createdAt) {
        InterviewMessage message = new InterviewMessage();
        message.setId(sessionId * 10);
        message.setSessionId(sessionId);
        message.setRole("user");
        message.setMessageType("ANSWER");
        message.setContent("answer");
        message.setQuestionNo(1);
        message.setCreatedAt(createdAt);
        return message;
    }

    private AnswerEvaluation evaluation(Long sessionId, int score) {
        AnswerEvaluation evaluation = new AnswerEvaluation();
        evaluation.setId(sessionId * 100);
        evaluation.setSessionId(sessionId);
        evaluation.setMessageId(sessionId * 10);
        evaluation.setQuestionNo(1);
        evaluation.setScore(score);
        evaluation.setLevel("good");
        evaluation.setFollowUpNeeded(false);
        evaluation.setCreatedAt(LocalDateTime.now());
        return evaluation;
    }
}
