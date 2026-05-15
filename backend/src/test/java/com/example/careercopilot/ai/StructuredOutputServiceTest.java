package com.example.careercopilot.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StructuredOutputServiceTest {

    private final StructuredOutputService service = new StructuredOutputService(new ObjectMapper());

    @Test
    void parsesMarkdownFencedJson() {
        EvaluationPayload payload = service.parse(
            "```json\n{\"score\":78,\"hitPoints\":[\"B+ tree\"]}\n```",
            EvaluationPayload.class
        );

        assertEquals(78, payload.score());
        assertEquals(List.of("B+ tree"), payload.hitPoints());
    }

    @Test
    void rejectsNonJsonOutputWithClearError() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> service.parse("I cannot return JSON", EvaluationPayload.class)
        );

        assertEquals("Model response is not valid EvaluationPayload JSON", exception.getMessage());
    }

    record EvaluationPayload(int score, List<String> hitPoints) {}
}
