package com.example.careercopilot.dashboard;

import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.dashboard.dto.response.DashboardAbilityVO;
import com.example.careercopilot.dashboard.dto.response.DashboardLatestTrainingVO;
import com.example.careercopilot.dashboard.dto.response.DashboardStatVO;
import com.example.careercopilot.dashboard.dto.response.DashboardSummaryResponse;
import com.example.careercopilot.dashboard.dto.response.DashboardTaskVO;
import com.example.careercopilot.dashboard.dto.response.DashboardTrainingVO;
import com.example.careercopilot.interview.AnswerEvaluation;
import com.example.careercopilot.interview.InterviewMessage;
import com.example.careercopilot.interview.InterviewPersistenceService;
import com.example.careercopilot.interview.InterviewSession;
import com.example.careercopilot.learning.LearningPlan;
import com.example.careercopilot.learning.LearningPlanPersistenceService;
import com.example.careercopilot.user.UserProfile;
import com.example.careercopilot.user.UserProfilePersistenceService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class DashboardService {

    private static final DateTimeFormatter TRAINED_AT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final List<String> ABILITY_ORDER = List.of("Java基础", "JVM", "并发", "Redis", "MySQL", "项目");

    private final UserProfilePersistenceService userPersistence;
    private final AuthService authService;
    private final InterviewPersistenceService interviewPersistence;
    private final LearningPlanPersistenceService learningPlanPersistence;
    private final ObjectMapper objectMapper;

    public DashboardService(UserProfilePersistenceService userPersistence, AuthService authService,
                            InterviewPersistenceService interviewPersistence,
                            LearningPlanPersistenceService learningPlanPersistence,
                            ObjectMapper objectMapper) {
        this.userPersistence = userPersistence;
        this.authService = authService;
        this.interviewPersistence = interviewPersistence;
        this.learningPlanPersistence = learningPlanPersistence;
        this.objectMapper = objectMapper;
    }

    public DashboardSummaryResponse summary() {
        Long userId = authService.currentUser().userId();
        String greetingName = userPersistence.findById(userId)
            .map(UserProfile::getNickname)
            .orElse("用户");

        List<InterviewSession> sessions = interviewPersistence.findSessionsByUser(userId);
        List<InterviewSession> scoredSessions = sessions.stream()
            .filter(session -> session.getTotalScore() != null)
            .toList();
        int averageScore = averageSessionScore(scoredSessions);
        int todayAnswerCount = todayAnswerCount(sessions);
        DashboardLatestTrainingVO latestTraining = latestTraining(scoredSessions);
        List<DashboardAbilityVO> abilityData = abilityData(sessions);
        List<DashboardTaskVO> todayTasks = todayTasks(userId);
        List<DashboardTrainingVO> recommendations = recommendedTrainings(abilityData);

        return new DashboardSummaryResponse(
            greetingName,
            streakDays(sessions),
            List.of(
                new DashboardStatVO("综合能力评分", String.valueOf(averageScore),
                    scoredSessions.isEmpty() ? "暂无完成面试" : "最近面试均分", "green"),
                new DashboardStatVO("面试训练次数", String.valueOf(sessions.size()), "总次数", "blue"),
                new DashboardStatVO("今日训练题数", String.valueOf(todayAnswerCount), "今日完成", "purple"),
                new DashboardStatVO("连续学习天数", String.valueOf(streakDays(sessions)), "天", "cyan")
            ),
            latestTraining,
            abilityData,
            todayTasks,
            recommendations
        );
    }

    private int averageSessionScore(List<InterviewSession> sessions) {
        if (sessions.isEmpty()) {
            return 0;
        }
        return (int) Math.round(sessions.stream()
            .map(InterviewSession::getTotalScore)
            .filter(Objects::nonNull)
            .mapToInt(Integer::intValue)
            .average()
            .orElse(0));
    }

    private int todayAnswerCount(List<InterviewSession> sessions) {
        LocalDate today = LocalDate.now();
        return sessions.stream()
            .flatMap(session -> interviewPersistence.findMessages(session.getId()).stream())
            .filter(message -> "user".equals(message.getRole()) || "ANSWER".equals(message.getMessageType()))
            .filter(message -> message.getCreatedAt() != null && message.getCreatedAt().toLocalDate().equals(today))
            .mapToInt(message -> 1)
            .sum();
    }

    private DashboardLatestTrainingVO latestTraining(List<InterviewSession> scoredSessions) {
        return scoredSessions.stream()
            .max(Comparator.comparing(this::sessionTime))
            .map(session -> new DashboardLatestTrainingVO(
                session.getTitle(),
                session.getTotalScore(),
                durationMinutes(session),
                TRAINED_AT_FORMATTER.format(sessionTime(session))
            ))
            .orElse(new DashboardLatestTrainingVO("暂无训练记录", 0, 0, ""));
    }

    private List<DashboardAbilityVO> abilityData(List<InterviewSession> sessions) {
        Map<String, List<Integer>> scoresBySubject = new LinkedHashMap<>();
        for (String subject : ABILITY_ORDER) {
            scoresBySubject.put(subject, new ArrayList<>());
        }

        for (InterviewSession session : sessions) {
            String subject = subjectFor(session.getInterviewType());
            List<AnswerEvaluation> evaluations = interviewPersistence.findEvaluations(session.getId());
            if (!evaluations.isEmpty()) {
                for (AnswerEvaluation evaluation : evaluations) {
                    if (evaluation.getScore() != null) {
                        scoresBySubject.computeIfAbsent(subject, ignored -> new ArrayList<>()).add(evaluation.getScore());
                    }
                }
            } else if (session.getTotalScore() != null) {
                scoresBySubject.computeIfAbsent(subject, ignored -> new ArrayList<>()).add(session.getTotalScore());
            }
        }

        return ABILITY_ORDER.stream()
            .map(subject -> {
                List<Integer> scores = scoresBySubject.getOrDefault(subject, List.of());
                int score = scores.isEmpty()
                    ? 0
                    : (int) Math.round(scores.stream().mapToInt(Integer::intValue).average().orElse(0));
                int last = scores.isEmpty() ? 0 : scores.get(scores.size() - 1);
                return new DashboardAbilityVO(subject, score, last);
            })
            .toList();
    }

    private List<DashboardTaskVO> todayTasks(Long userId) {
        return learningPlanPersistence.findByUser(userId).stream()
            .filter(plan -> "ACTIVE".equals(plan.getStatus()))
            .max(Comparator.comparing(this::planTime))
            .map(this::tasksFromPlan)
            .orElse(List.of());
    }

    private List<DashboardTaskVO> tasksFromPlan(LearningPlan plan) {
        JsonNode days = daysNode(plan);
        if (days == null || !days.isArray()) {
            return List.of();
        }

        List<DashboardTaskVO> tasks = new ArrayList<>();
        for (JsonNode day : days) {
            boolean done = "DONE".equals(day.path("status").asText());
            JsonNode taskArray = day.path("tasks");
            if (!taskArray.isArray()) {
                continue;
            }
            String topic = day.path("topic").asText("学习任务");
            for (JsonNode task : taskArray) {
                String taskText = task.asText();
                tasks.add(new DashboardTaskVO(taskText, done ? taskText : topic, "20 min", done));
                if (tasks.size() >= 3) {
                    return tasks;
                }
            }
        }
        return tasks;
    }

    private JsonNode daysNode(LearningPlan plan) {
        JsonNode planJson = plan.getPlanJson();
        if (planJson == null) {
            return null;
        }
        try {
            JsonNode root = planJson.isTextual() ? objectMapper.readTree(planJson.asText()) : planJson;
            return root.get("days");
        } catch (Exception ignored) {
            return null;
        }
    }

    private List<DashboardTrainingVO> recommendedTrainings(List<DashboardAbilityVO> abilityData) {
        List<DashboardTrainingVO> trainings = abilityData.stream()
            .sorted(Comparator
                .comparing((DashboardAbilityVO item) -> item.score() == 0 ? 1 : 0)
                .thenComparing(DashboardAbilityVO::score))
            .limit(4)
            .map(item -> new DashboardTrainingVO(
                item.subject() + " 专项训练",
                difficultyStars(item.score()),
                "/interviews/create"
            ))
            .toList();
        return trainings.isEmpty()
            ? List.of(new DashboardTrainingVO("Java基础 专项训练", "★★★☆☆", "/interviews/create"))
            : trainings;
    }

    private LocalDateTime planTime(LearningPlan plan) {
        if (plan.getUpdatedAt() != null) {
            return plan.getUpdatedAt();
        }
        if (plan.getCreatedAt() != null) {
            return plan.getCreatedAt();
        }
        return LocalDateTime.MIN;
    }

    private String difficultyStars(int score) {
        if (score == 0) {
            return "★★☆☆☆";
        }
        if (score < 60) {
            return "★★★☆☆";
        }
        if (score < 80) {
            return "★★★★☆";
        }
        return "★★★★★";
    }

    private int streakDays(List<InterviewSession> sessions) {
        LocalDate cursor = LocalDate.now();
        int streak = 0;
        List<LocalDate> trainingDays = sessions.stream()
            .map(this::sessionTime)
            .filter(Objects::nonNull)
            .map(LocalDateTime::toLocalDate)
            .distinct()
            .toList();
        while (trainingDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int durationMinutes(InterviewSession session) {
        if (session.getStartedAt() == null || session.getFinishedAt() == null) {
            return 0;
        }
        return (int) Math.max(0, Duration.between(session.getStartedAt(), session.getFinishedAt()).toMinutes());
    }

    private LocalDateTime sessionTime(InterviewSession session) {
        if (session.getFinishedAt() != null) {
            return session.getFinishedAt();
        }
        if (session.getStartedAt() != null) {
            return session.getStartedAt();
        }
        if (session.getUpdatedAt() != null) {
            return session.getUpdatedAt();
        }
        return session.getCreatedAt();
    }

    private String subjectFor(String interviewType) {
        return switch (interviewType) {
            case "JVM" -> "JVM";
            case "JUC" -> "并发";
            case "REDIS" -> "Redis";
            case "MYSQL" -> "MySQL";
            case "PROJECT_DEEP_DIVE" -> "项目";
            default -> "Java基础";
        };
    }
}
