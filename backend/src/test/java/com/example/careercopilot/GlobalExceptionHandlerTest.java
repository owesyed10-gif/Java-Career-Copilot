package com.example.careercopilot;

import com.example.careercopilot.common.ApiResponse;
import com.example.careercopilot.common.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void badRequestDoesNotExposeInternalValidationDetails() {
        ApiResponse<Void> response = handler.handleBadRequest(
            new IllegalArgumentException("sensitive validation object and class names")
        );

        assertEquals(40001, response.code());
        assertEquals("Invalid request parameters", response.message());
        assertFalse(response.message().contains("sensitive"));
    }

    @Test
    void serverErrorDoesNotExposeInternalExceptionMessage() {
        ApiResponse<Void> response = handler.handleServerError(
            new RuntimeException("database password and internal host")
        );

        assertEquals(50000, response.code());
        assertEquals("Service temporarily unavailable", response.message());
        assertFalse(response.message().contains("database"));
    }
}
