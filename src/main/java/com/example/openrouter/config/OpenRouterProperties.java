package com.example.openrouter.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OpenRouterProperties {
    
    @Value("${openrouter.api.url}")
    private String apiUrl;
    
    @Value("${openrouter.api.key}")
    private String apiKey;
    
    @Value("${openrouter.default.model}")
    private String defaultModel;

    @Value("${openrouter.persona.system.prompt:You are a helpful assistant.}")
    private String systemPrompt;

    public String getApiUrl() {
        return apiUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }
}
