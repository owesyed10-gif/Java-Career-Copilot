package com.example.careercopilot.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class StructuredOutputService {

    private static final Logger log = LoggerFactory.getLogger(StructuredOutputService.class);
    private static final int LOG_PREVIEW_LENGTH = 200;

    private final ObjectMapper objectMapper;

    public StructuredOutputService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T> T parse(String content, Class<T> responseType) {
        String json = extractJson(content);
        try {
            return objectMapper.readValue(json, responseType);
        } catch (JsonProcessingException exception) {
            log.warn("Invalid structured model response for {}: {}",
                responseType.getSimpleName(), preview(content));
            throw new IllegalArgumentException(
                "Model response is not valid " + responseType.getSimpleName() + " JSON",
                exception
            );
        }
    }

    private String extractJson(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            int firstLineEnd = trimmed.indexOf('\n');
            int closingFence = trimmed.lastIndexOf("```");
            if (firstLineEnd >= 0 && closingFence > firstLineEnd) {
                return trimmed.substring(firstLineEnd + 1, closingFence).trim();
            }
        }
        return trimmed;
    }

    private String preview(String content) {
        if (content == null) {
            return "<null>";
        }
        String normalized = content.replaceAll("\\s+", " ").trim();
        return normalized.length() <= LOG_PREVIEW_LENGTH
            ? normalized
            : normalized.substring(0, LOG_PREVIEW_LENGTH) + "...";
    }
}
