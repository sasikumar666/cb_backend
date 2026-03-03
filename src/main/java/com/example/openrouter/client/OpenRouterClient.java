package com.example.openrouter.client;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.example.openrouter.config.OpenRouterProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import reactor.core.publisher.Flux;

@Component
public class OpenRouterClient {

    private static final Logger log = LoggerFactory.getLogger(OpenRouterClient.class);

    private final WebClient webClient;
    private final OpenRouterProperties config;
    private final ObjectMapper objectMapper;

    public OpenRouterClient(OpenRouterProperties config) {
        this.config = config;
        this.objectMapper = new ObjectMapper();
        this.webClient = WebClient.builder()
                .baseUrl(config.getApiUrl().replace("/chat/completions", ""))
                .defaultHeader("Authorization", "Bearer " + config.getApiKey())
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public Flux<String> streamChat(String message, String model, Double temperature, Integer maxTokens) {
        Map<String, Object> requestBody = new HashMap<>();
        
        String modelToUse = (model != null && !model.isEmpty()) ? model : config.getDefaultModel();
        requestBody.put("model", modelToUse);
        requestBody.put("stream", true);
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", config.getSystemPrompt());
        messages.add(systemMessage);
        
        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", message);
        messages.add(userMessage);
        
        requestBody.put("messages", messages);
        
        if (temperature != null) {
            requestBody.put("temperature", temperature);
        }
        if (maxTokens != null) {
            requestBody.put("max_tokens", maxTokens);
        }

        log.debug("Sending streaming chat request with model: {}", modelToUse);

        return webClient.post()
                .uri("/chat/completions")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(DataBuffer.class)
                .map(dataBuffer -> {
                    String content = dataBuffer.toString(StandardCharsets.UTF_8);
                    DataBufferUtils.release(dataBuffer);
                    return content;
                })
                .flatMap(chunk -> {
                    String[] lines = chunk.split("\n");
                    return Flux.fromArray(lines)
                            .filter(line -> !line.trim().isEmpty());
                })
                .flatMap(this::parseSSELine)
                .filter(token -> token != null && !token.isEmpty())
                .timeout(Duration.ofMinutes(5))
                .onErrorResume(WebClientResponseException.class, error -> {
                    log.error("HTTP error response: {} - {}", error.getStatusCode(), error.getResponseBodyAsString());
                    return Flux.just("[ERROR] HTTP " + error.getStatusCode() + ": " + error.getMessage());
                })
                .onErrorResume(Exception.class, error -> {
                    log.error("Stream error: {}", error.getMessage(), error);
                    return Flux.just("[ERROR] " + error.getMessage());
                });
    }

    private Flux<String> parseSSELine(String line) {
        if (line == null || line.trim().isEmpty()) {
            return Flux.empty();
        }

        String trimmed = line.trim();
        if (trimmed.equals("data: [DONE]")) {
            return Flux.empty();
        }

        if (!trimmed.startsWith("data: ")) {
            return Flux.empty();
        }

        String jsonStr = trimmed.substring(6).trim();
        if (jsonStr.isEmpty() || jsonStr.equals("[DONE]")) {
            return Flux.empty();
        }

        try {
            JsonNode jsonNode = objectMapper.readTree(jsonStr);
            JsonNode choices = jsonNode.path("choices");
            if (choices.isArray() && choices.size() > 0) {
                JsonNode delta = choices.get(0).path("delta");
                JsonNode content = delta.path("content");
                
                if (content.isTextual() && !content.asText().isEmpty()) {
                    return Flux.just(content.asText());
                }
            }
        } catch (Exception e) {
            log.debug("Failed to parse SSE line: {}", line);
        }

        return Flux.empty();
    }
}
