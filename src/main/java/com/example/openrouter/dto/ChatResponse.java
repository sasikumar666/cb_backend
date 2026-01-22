package com.example.openrouter.dto;

public class ChatResponse {
    
    private String response;
    private String model;
    private String error;

    public ChatResponse() {
    }

    public ChatResponse(String response, String model) {
        this.response = response;
        this.model = model;
    }

    public ChatResponse(String error) {
        this.error = error;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
