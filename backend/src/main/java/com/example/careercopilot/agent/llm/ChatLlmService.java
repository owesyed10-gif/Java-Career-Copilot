package com.example.careercopilot.agent.llm;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.careercopilot.ai.ChatModelClient;
import com.example.careercopilot.ai.StructuredOutputService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

@Service
public class ChatLlmService implements ChatModelClient {

    private static final Logger log = LoggerFactory.getLogger(ChatLlmService.class);

    private final LlmProviderSelector providerSelector;
    private final StructuredOutputService structuredOutputService;
    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatLlmService(LlmProviderSelector providerSelector,
                          StructuredOutputService structuredOutputService,
                          RestClient.Builder restClientBuilder) {
        this.providerSelector = providerSelector;
        this.structuredOutputService = structuredOutputService;
        this.restClientBuilder = restClientBuilder;
        log.info("LLM chat service initialized with multi-provider support");
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        MultiLlmProperties.LlmProviderConfig config = providerSelector.getDefaultProvider();
        
        // 调试日志：显示使用的Provider和API Key前缀
        log.debug("Using LLM model '{}' at {}", config.getModel(), config.getApiBaseUrl());
        
        RestClient restClient = restClientBuilder.clone()
            .baseUrl(config.getApiBaseUrl())
            .defaultHeader("Authorization", "Bearer " + config.getApiKey())
            .build();
        
        ChatRequest request = new ChatRequest(
            config.getModel(),
            List.of(
                new ChatMessage("system", systemPrompt),
                new ChatMessage("user", userPrompt)
            ),
            config.getTemperature(),
            config.getMaxTokens()
        );

        ChatResponse response = restClient.post()
            .uri(config.getChatCompletionsPath())
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(ChatResponse.class);

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new RuntimeException("Empty chat response");
        }

        return response.choices().get(0).message().content();
    }

    public <T> T chatForJson(String systemPrompt, String userPrompt, Class<T> responseType) {
        String content = chat(systemPrompt, userPrompt);
        return structuredOutputService.parse(content, responseType);
    }

    public String chatStream(String systemPrompt, String userPrompt, Consumer<String> onDelta) {
        MultiLlmProperties.LlmProviderConfig config = providerSelector.getDefaultProvider();
        RestClient restClient = restClientBuilder.clone()
            .baseUrl(config.getApiBaseUrl())
            .defaultHeader("Authorization", "Bearer " + config.getApiKey())
            .build();
        StreamChatRequest request = new StreamChatRequest(
            config.getModel(),
            List.of(new ChatMessage("system", systemPrompt), new ChatMessage("user", userPrompt)),
            config.getTemperature(),
            config.getMaxTokens(),
            true
        );

        return restClient.post()
            .uri(config.getChatCompletionsPath())
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .body(request)
            .exchange((httpRequest, response) -> {
                if (!response.getStatusCode().is2xxSuccessful()) {
                    throw new RuntimeException("Streaming chat failed with status " + response.getStatusCode());
                }
                StringBuilder completed = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    response.getBody(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data:")) {
                            continue;
                        }
                        String data = line.substring(5).trim();
                        if (data.isEmpty() || "[DONE]".equals(data)) {
                            continue;
                        }
                        StreamChatResponse chunk = objectMapper.readValue(data, StreamChatResponse.class);
                        if (chunk.choices() == null || chunk.choices().isEmpty()) {
                            continue;
                        }
                        ChatDelta chatDelta = chunk.choices().get(0).delta();
                        String delta = chatDelta != null ? chatDelta.content() : null;
                        if (delta != null && !delta.isEmpty()) {
                            completed.append(delta);
                            onDelta.accept(delta);
                        }
                    }
                }
                if (completed.isEmpty()) {
                    throw new RuntimeException("Empty streaming chat response");
                }
                return completed.toString();
            });
    }

    public boolean isAvailable() {
        try {
            MultiLlmProperties.LlmProviderConfig config = providerSelector.getDefaultProvider();
            return config != null && config.getApiKey() != null && !config.getApiKey().isBlank();
        } catch (Exception e) {
            return false;
        }
    }

    record ChatRequest(String model, List<ChatMessage> messages, double temperature,
                       @JsonProperty("max_tokens") int maxTokens) {}

    record StreamChatRequest(String model, List<ChatMessage> messages, double temperature,
                             @JsonProperty("max_tokens") int maxTokens, boolean stream) {}

    record ChatMessage(String role, String content) {}

    record ChatResponse(List<Choice> choices) {}

    record Choice(ChatMessage message) {}

    record StreamChatResponse(List<StreamChoice> choices) {}

    record StreamChoice(ChatDelta delta) {}

    record ChatDelta(String content) {}
}
