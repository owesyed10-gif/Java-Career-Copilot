package com.example.careercopilot.agent.llm;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.assertSame;

class LlmProviderSelectorTest {

    @Test
    void skipsDefaultProviderWhenApiKeyIsBlank() {
        MultiLlmProperties properties = new MultiLlmProperties();
        properties.setDefaultProvider("blank");
        MultiLlmProperties.LlmProviderConfig blank = provider("");
        MultiLlmProperties.LlmProviderConfig configured = provider("usable-key");
        LinkedHashMap<String, MultiLlmProperties.LlmProviderConfig> providers = new LinkedHashMap<>();
        providers.put("blank", blank);
        providers.put("configured", configured);
        properties.setProviders(providers);

        assertSame(configured, new LlmProviderSelector(properties).getDefaultProvider());
    }

    private MultiLlmProperties.LlmProviderConfig provider(String apiKey) {
        MultiLlmProperties.LlmProviderConfig config = new MultiLlmProperties.LlmProviderConfig();
        config.setEnabled(true);
        config.setApiKey(apiKey);
        return config;
    }
}
