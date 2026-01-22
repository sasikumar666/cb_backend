package com.example.openrouter.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenRouterConfig {
    
    @Value("${openrouter.api.url}")
    private String apiUrl;
    
    @Value("${openrouter.api.key}")
    private String apiKey;
    
    @Value("${openrouter.default.model}")
    private String defaultModel;

    public String getApiUrl() {
        return apiUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getDefaultModel() {
        return defaultModel;
    }
}
