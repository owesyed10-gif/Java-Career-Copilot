package com.example.careercopilot.learning;

import com.example.careercopilot.agent.tool.LearningPlanTool;
import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.interview.InterviewPersistenceService;
import com.example.careercopilot.interview.InterviewReport;
import com.example.careercopilot.interview.InterviewSession;
import com.example.careercopilot.learning.dto.request.GenerateLearningPlanRequest;
import com.example.careercopilot.learning.dto.response.LearningPlanDayVO;
import com.example.careercopilot.learning.dto.response.LearningPlanResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class LearningPlanService {

    private static final Logger log = LoggerFactory.getLogger(LearningPlanService.class);

    private final LearningPlanPersistenceService persistence;
    private final LearningPlanMapper mapper;
    private final InterviewPersistenceService interviewPersistence;
    private final LearningPlanTool learningPlanTool;
    private final ObjectMapper objectMapper;
    private final AuthService authService;

    public LearningPlanService(LearningPlanPersistenceService persistence, LearningPlanMapper mapper,
                               InterviewPersistenceService interviewPersistence,
                               LearningPlanTool learningPlanTool,
                               ObjectMapper objectMapper, AuthService authService) {
        this.persistence = persistence;
        this.mapper = mapper;
        this.interviewPersistence = interviewPersistence;
        this.learningPlanTool = learningPlanTool;
        this.objectMapper = objectMapper;
        this.authService = authService;
    }

    public LearningPlanResponse generate(GenerateLearningPlanRequest request) {
        InterviewReport sourceReport = requireOwnedReport(request.reportId());

        LearningPlan plan = new LearningPlan();
        plan.setUserId(authService.currentUser().userId());
        plan.setSourceReportId(sourceReport.getId());
        plan.setPlanType(request.planType());
        plan.setStatus("ACTIVE");

        List<String> weaknesses = jsonStringList(sourceReport.getWeaknessPoints());
        List<String> topics = weaknesses.isEmpty()
            ? recommendedTopics(sourceReport.getReportJson())
            : weaknesses;
        plan.setPlanJson(learningPlanTool.generate(request.planType(), topics));
        plan.setDays(countDays(plan.getPlanJson()));

        plan.setTitle(extractTitleFromPlan(plan.getPlanJson(), request.planType()));

        LearningPlan saved = persistence.save(plan);
        return mapper.toPlanResponse(saved);
    }

    public List<LearningPlanResponse> list() {
        return persistence.findByUser(authService.currentUser().userId()).stream()
            .map(mapper::toPlanResponse)
            .toList();
    }

    public LearningPlanResponse completeTask(long planId, String taskId) {
        LearningPlan plan = requireOwnedPlan(planId);

        List<LearningPlanDayVO> days = mapper.toPlanResponse(plan).days();
        if (days != null) {
            updateTaskInPlanJson(plan, taskId);
            plan = persistence.save(plan);
        }
        return mapper.toPlanResponse(plan);
    }

    private InterviewReport requireOwnedReport(long reportId) {
        InterviewReport report = interviewPersistence.findReportById(reportId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "面试报告不存在"));
        InterviewSession session = interviewPersistence.findSession(report.getSessionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "面试报告不存在"));
        Long currentUserId = authService.currentUser().userId();
        if (!currentUserId.equals(session.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "面试报告不存在");
        }
        return report;
    }

    private LearningPlan requireOwnedPlan(long planId) {
        LearningPlan plan = persistence.findById(planId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "学习计划不存在"));
        Long currentUserId = authService.currentUser().userId();
        if (!currentUserId.equals(plan.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "学习计划不存在");
        }
        return plan;
    }

    private List<String> jsonStringList(JsonNode node) {
        if (node == null) return List.of();
        try {
            JsonNode value = node.isTextual() ? objectMapper.readTree(node.asText()) : node;
            return objectMapper.convertValue(
                value,
                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
            );
        } catch (Exception exception) {
            log.warn("Failed to read report weaknesses", exception);
            return List.of();
        }
    }

    private List<String> recommendedTopics(JsonNode reportJson) {
        if (reportJson == null) {
            return List.of();
        }
        try {
            JsonNode root = reportJson.isTextual() ? objectMapper.readTree(reportJson.asText()) : reportJson;
            return jsonStringList(root.get("recommendedTopics"));
        } catch (Exception exception) {
            log.warn("Failed to read report recommended topics", exception);
            return List.of();
        }
    }

    private int countDays(JsonNode planJson) {
        if (planJson != null && planJson.has("days")) {
            return planJson.get("days").size();
        }
        return 7;
    }

    private String extractTitleFromPlan(JsonNode planJson, String planType) {
        try {
            if (planJson != null && planJson.has("days") && planJson.get("days").get(0) != null) {
                String topic = planJson.get("days").get(0).get("topic").asText();
                return topic + "学习计划";
            }
        } catch (Exception ignored) {
        }
        return "SEVEN_DAYS".equals(planType) ? "7天学习计划" : "30天系统学习计划";
    }

    private void updateTaskInPlanJson(LearningPlan plan, String taskId) {
        try {
            JsonNode planNode = plan.getPlanJson();
            ObjectNode root;
            if (planNode.isTextual()) {
                root = (ObjectNode) objectMapper.readTree(planNode.asText());
            } else {
                root = (ObjectNode) planNode;
            }
            ArrayNode daysArray = (ArrayNode) root.get("days");
            if (daysArray != null) {
                for (int i = 0; i < daysArray.size(); i++) {
                    ObjectNode day = (ObjectNode) daysArray.get(i);
                    ArrayNode tasks = (ArrayNode) day.get("tasks");
                    if (tasks != null) {
                        for (int j = 0; j < tasks.size(); j++) {
                            if (taskId.equals(tasks.get(j).asText())) {
                                day.put("status", "DONE");
                                break;
                            }
                        }
                    }
                }
            }
            plan.setPlanJson(root);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to update plan JSON", e);
        }
    }
}
