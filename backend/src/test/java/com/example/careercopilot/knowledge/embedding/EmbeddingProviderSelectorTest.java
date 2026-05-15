package com.example.careercopilot.knowledge.embedding;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.assertSame;

class EmbeddingProviderSelectorTest {

    @Test
    void skipsDefaultProviderWhenApiKeyIsBlank() {
        MultiEmbeddingProperties properties = new MultiEmbeddingProperties();
        properties.setDefaultProvider("blank");
        MultiEmbeddingProperties.EmbeddingProviderConfig blank = provider("");
        MultiEmbeddingProperties.EmbeddingProviderConfig configured = provider("usable-key");
        LinkedHashMap<String, MultiEmbeddingProperties.EmbeddingProviderConfig> providers = new LinkedHashMap<>();
        providers.put("blank", blank);
        providers.put("configured", configured);
        properties.setProviders(providers);

        assertSame(configured, new EmbeddingProviderSelector(properties).getDefaultProvider());
    }

    private MultiEmbeddingProperties.EmbeddingProviderConfig provider(String apiKey) {
        MultiEmbeddingProperties.EmbeddingProviderConfig config =
            new MultiEmbeddingProperties.EmbeddingProviderConfig();
        config.setEnabled(true);
        config.setApiKey(apiKey);
        return config;
    }
}
