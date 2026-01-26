package com.example.openrouter.service;

import com.example.openrouter.client.OpenRouterClient;
import com.example.openrouter.config.OpenRouterConfig;
import com.example.openrouter.dto.ChatRequest;
import com.example.openrouter.dto.ChatResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OpenRouterService {

    private final RestTemplate restTemplate;
    private final OpenRouterConfig config;
    private final ObjectMapper objectMapper;
    private final OpenRouterClient openRouterClient;

    public OpenRouterService(OpenRouterConfig config, OpenRouterClient openRouterClient) {
        this.config = config;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.openRouterClient = openRouterClient;
    }

    public ChatResponse chat(ChatRequest request) {
        try {
            // Prepare request body for OpenRouter API
            Map<String, Object> requestBody = new HashMap<>();
            
            // Use provided model or default
            String model = request.getModel() != null && !request.getModel().isEmpty() 
                ? request.getModel() 
                : config.getDefaultModel();
            requestBody.put("model", model);

            // Prepare messages
            List<Map<String, String>> messages = new ArrayList<>();
            
            // If messages list is provided, use it; otherwise use the single message
            if (request.getMessages() != null && !request.getMessages().isEmpty()) {
                for (String msg : request.getMessages()) {
                    Map<String, String> message = new HashMap<>();
                    message.put("role", "user");
                    message.put("content", msg);
                    messages.add(message);
                }
            } else {
                Map<String, String> message = new HashMap<>();
                message.put("role", "user");
                message.put("content", request.getMessage());
                messages.add(message);
            }
            
            requestBody.put("messages", messages);

            // Add optional parameters
            if (request.getTemperature() != null) {
                requestBody.put("temperature", request.getTemperature());
            }
            if (request.getMaxTokens() != null) {
                requestBody.put("max_tokens", request.getMaxTokens());
            }

            // Set up headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getApiKey());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call
            ResponseEntity<String> response = restTemplate.exchange(
                config.getApiUrl(),
                HttpMethod.POST,
                entity,
                String.class
            );

            // Parse response
            JsonNode jsonNode = objectMapper.readTree(response.getBody());
            String content = jsonNode
                .path("choices")
                .get(0)
                .path("message")
                .path("content")
                .asText();

            String usedModel = jsonNode.path("model").asText();

            return new ChatResponse(content, usedModel);

        } catch (Exception e) {
            return new ChatResponse("Error calling Hugging Face API: " + e.getMessage());
        }
    }

    public Flux<String> streamChat(ChatRequest request) {
        String message = request.getMessage();
        if (message == null && request.getMessages() != null && !request.getMessages().isEmpty()) {
            message = String.join(" ", request.getMessages());
        }
        
        return openRouterClient.streamChat(
            message,
            request.getModel(),
            request.getTemperature(),
            request.getMaxTokens()
        );
    }
}
