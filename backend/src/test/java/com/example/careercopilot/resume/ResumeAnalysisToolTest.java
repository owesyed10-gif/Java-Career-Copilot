package com.example.careercopilot.resume;

import com.example.careercopilot.agent.llm.ChatLlmService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResumeAnalysisToolTest {

    @Test
    void returnsStructuredSkillsProjectsRisksAndDeepDiveQuestions() {
        ChatLlmService llm = mock(ChatLlmService.class);
        ResumeAnalysisPayload expected = new ResumeAnalysisPayload(
            5,
            "Senior Java Engineer",
            List.of("Java", "Redis"),
            List.of(new ResumeAnalysisPayload.ProjectPayload(
                "Payment platform",
                "Backend engineer",
                "Payment and refund processing",
                List.of("Java", "Redis"),
                List.of("payment", "idempotency"),
                List.of("Explain fund consistency"),
                List.of("How do you prevent duplicate refunds?")
            )),
            List.of("Quantify performance improvements")
        );
        when(llm.chatForJson(anyString(), anyString(), any())).thenReturn(expected);

        ResumeAnalysisPayload result = new ResumeAnalysisTool(llm).analyze(
            "Five years of Java development. Built a Redis-backed payment platform."
        );

        assertEquals(List.of("Java", "Redis"), result.skills());
        assertEquals("Payment platform", result.projects().getFirst().name());
        assertEquals(List.of("Explain fund consistency"), result.projects().getFirst().riskPoints());
        assertEquals(
            List.of("How do you prevent duplicate refunds?"),
            result.projects().getFirst().deepDiveQuestions()
        );
    }
}
