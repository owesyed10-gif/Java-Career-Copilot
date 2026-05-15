package com.example.careercopilot;

import com.example.careercopilot.agent.tool.LearningPlanTool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LearningPlanToolTest {

    @Test
    void fallbackPlanCoversEveryReportWeakness() {
        LearningPlanTool tool = new LearningPlanTool(null, new ObjectMapper());

        JsonNode plan = tool.generate("SEVEN_DAYS", List.of("JVM GC", "ThreadLocal"));

        List<String> topics = StreamSupport.stream(plan.get("days").spliterator(), false)
            .map(day -> day.get("topic").asText())
            .toList();
        assertTrue(topics.contains("JVM GC"));
        assertTrue(topics.contains("ThreadLocal"));
    }
}
