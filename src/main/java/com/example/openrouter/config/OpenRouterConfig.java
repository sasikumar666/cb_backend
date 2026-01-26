package com.example.openrouter.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenRouterConfig {
    
    @Value("${huggingface.api.url}")
    private String apiUrl;
    
    @Value("${huggingface.api.key}")
    private String apiKey;
    
    @Value("${huggingface.default.model}")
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
