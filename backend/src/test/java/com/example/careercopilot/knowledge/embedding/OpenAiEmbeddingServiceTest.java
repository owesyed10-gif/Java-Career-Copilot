package com.example.careercopilot.knowledge.embedding;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiEmbeddingServiceTest {

    @Test
    void rejectsEmbeddingWithUnexpectedDimension() {
        MultiEmbeddingProperties properties = new MultiEmbeddingProperties();
        properties.setDefaultProvider("test");
        MultiEmbeddingProperties.EmbeddingProviderConfig config =
            new MultiEmbeddingProperties.EmbeddingProviderConfig();
        config.setApiKey("test-key");
        config.setApiBaseUrl("https://embedding.example.com");
        config.setEmbeddingsPath("/v1/embeddings");
        config.setModel("test-embedding");
        config.setDimension(3);
        properties.setProviders(java.util.Map.of("test", config));
        EmbeddingProviderSelector selector = new EmbeddingProviderSelector(properties);

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(once(), requestTo("https://embedding.example.com/v1/embeddings"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"data\":[{\"embedding\":[0.1,0.2]}]}", MediaType.APPLICATION_JSON));

        OpenAiEmbeddingService service = new OpenAiEmbeddingService(selector, builder);

        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> service.embed("Redis")
        );
        assertEquals("Unexpected embedding dimension: 2", exception.getMessage());
        server.verify();
    }
}
