package com.example.careercopilot.knowledge.embedding;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class OpenAiEmbeddingService implements EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(OpenAiEmbeddingService.class);

    private final EmbeddingProviderSelector providerSelector;
    private final RestClient.Builder restClientBuilder;

    public OpenAiEmbeddingService(EmbeddingProviderSelector providerSelector,
                                  RestClient.Builder restClientBuilder) {
        this.providerSelector = providerSelector;
        this.restClientBuilder = restClientBuilder;
        log.info("Embedding service initialized with multi-provider support");
    }

    @Override
    public List<Float> embed(String text) {
        MultiEmbeddingProperties.EmbeddingProviderConfig config = providerSelector.getDefaultProvider();
        
        // 调试日志：显示使用的Provider和API Key前缀
        log.debug("Using embedding model '{}' at {}", config.getModel(), config.getApiBaseUrl());
        
        RestClient restClient = restClientBuilder.clone()
            .baseUrl(config.getApiBaseUrl())
            .defaultHeader("Authorization", "Bearer " + config.getApiKey())
            .build();
        
        EmbeddingRequest request = new EmbeddingRequest(text, config.getModel());
        EmbeddingResponse response = restClient.post()
            .uri(config.getEmbeddingsPath())
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(EmbeddingResponse.class);
        if (response == null || response.data() == null || response.data().isEmpty()) {
            throw new RuntimeException("Empty embedding response");
        }
        List<Float> embedding = response.data().get(0).embedding();
        if (embedding == null || embedding.size() != config.getDimension()) {
            int actualDimension = embedding == null ? 0 : embedding.size();
            throw new IllegalStateException("Unexpected embedding dimension: " + actualDimension);
        }
        return embedding;
    }

    @Override
    public int dimension() {
        return providerSelector.getDefaultProvider().getDimension();
    }

    record EmbeddingRequest(String input, String model) {}

    record EmbeddingResponse(List<EmbeddingData> data) {}

    record EmbeddingData(@JsonProperty("embedding") List<Float> embedding) {}
}
