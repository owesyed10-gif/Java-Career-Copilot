package com.example.careercopilot.agent.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class LlmProviderSelector {

    private static final Logger log = LoggerFactory.getLogger(LlmProviderSelector.class);

    private final MultiLlmProperties properties;

    public LlmProviderSelector(MultiLlmProperties properties) {
        this.properties = properties;
    }

    /**
     * 获取默认启用的Provider配置
     */
    public MultiLlmProperties.LlmProviderConfig getDefaultProvider() {
        String defaultProviderName = properties.getDefaultProvider();
        MultiLlmProperties.LlmProviderConfig config = properties.getProviderConfig(defaultProviderName);
        
        if (!isAvailable(config)) {
            // 如果默认Provider不可用，查找第一个可用的Provider
            config = findFirstAvailableProvider();
            if (config != null) {
                log.warn("Default provider '{}' is not available, using '{}' instead", 
                    defaultProviderName, getProviderName(config));
            }
        }
        
        if (config == null) {
            throw new IllegalStateException("No available LLM provider configured");
        }
        
        return config;
    }

    /**
     * 根据名称获取Provider配置
     */
    public MultiLlmProperties.LlmProviderConfig getProvider(String providerName) {
        MultiLlmProperties.LlmProviderConfig config = properties.getProviderConfig(providerName);
        if (config == null) {
            throw new IllegalArgumentException("Unknown LLM provider: " + providerName);
        }
        if (!isAvailable(config)) {
            throw new IllegalStateException("LLM provider is disabled or has no API key: " + providerName);
        }
        return config;
    }

    /**
     * 查找第一个可用的Provider
     */
    private MultiLlmProperties.LlmProviderConfig findFirstAvailableProvider() {
        return properties.getProviders().entrySet().stream()
            .filter(entry -> isAvailable(entry.getValue()))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(null);
    }

    /**
     * 检查是否有有效的API Key
     */
    private boolean hasValidApiKey(MultiLlmProperties.LlmProviderConfig config) {
        return config.getApiKey() != null && !config.getApiKey().isBlank();
    }

    private boolean isAvailable(MultiLlmProperties.LlmProviderConfig config) {
        return config != null && config.isEnabled() && hasValidApiKey(config);
    }

    /**
     * 获取Provider名称（用于日志）
     */
    private String getProviderName(MultiLlmProperties.LlmProviderConfig config) {
        return properties.getProviders().entrySet().stream()
            .filter(entry -> entry.getValue() == config)
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse("unknown");
    }
}
