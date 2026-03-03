package com.example.openrouter.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import com.example.openrouter.client.OpenRouterClient;
import com.example.openrouter.config.OpenRouterProperties;
import com.example.openrouter.dto.ChatRequest;
import com.example.openrouter.dto.ChatResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import reactor.core.publisher.Flux;

@Service
public class OpenRouterService {

    private static final Logger log = LoggerFactory.getLogger(OpenRouterService.class);

    private final RestTemplate restTemplate;
    private final OpenRouterProperties config;
    private final ObjectMapper objectMapper;
    private final OpenRouterClient openRouterClient;

    public OpenRouterService(OpenRouterProperties config, OpenRouterClient openRouterClient, RestTemplate restTemplate) {
        this.config = config;
        this.restTemplate = restTemplate;
        this.objectMapper = new ObjectMapper();
        this.openRouterClient = openRouterClient;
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

    public ChatResponse chat(ChatRequest request) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            
            String model = request.getModel() != null && !request.getModel().isEmpty() 
                ? request.getModel() 
                : config.getDefaultModel();
            requestBody.put("model", model);

            List<Map<String, String>> messages = new ArrayList<>();
            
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

            if (request.getTemperature() != null) {
                requestBody.put("temperature", request.getTemperature());
            }
            if (request.getMaxTokens() != null) {
                requestBody.put("max_tokens", request.getMaxTokens());
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getApiKey());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            log.debug("Sending non-streaming chat request with model: {}", model);
            
            ResponseEntity<String> response = restTemplate.exchange(
                config.getApiUrl(),
                HttpMethod.POST,
                entity,
                String.class
            );

            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("Non-2xx response from API: {}", response.getStatusCode());
                return new ChatResponse("Error: API returned " + response.getStatusCode());
            }

            JsonNode jsonNode = objectMapper.readTree(response.getBody());
            String content = jsonNode
                .path("choices")
                .get(0)
                .path("message")
                .path("content")
                .asText();

            String usedModel = jsonNode.path("model").asText();

            return new ChatResponse(content, usedModel);

        } catch (RestClientException e) {
            log.error("HTTP error calling API: {}", e.getMessage());
            return new ChatResponse("Error calling API: " + e.getMessage());
        } catch (Exception e) {
            log.error("Error calling API: {}", e.getMessage(), e);
            return new ChatResponse("Error calling API: " + e.getMessage());
        }
    }
}
