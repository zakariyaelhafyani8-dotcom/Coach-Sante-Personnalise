package com.gymtracker.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiClientProperties {
    private String nlpUrl = "http://localhost:8001";
    private String exerciseUrl = "http://localhost:8002";
    private String nutritionUrl = "http://localhost:8003";
    private String lifestyleUrl = "http://localhost:8004";
    private int connectTimeoutMs = 2000;
    private int readTimeoutMs = 8000;
    private int maxRetries = 2;
    private long retryBackoffMs = 200;

    public String getNlpUrl() { return nlpUrl; }
    public void setNlpUrl(String nlpUrl) { this.nlpUrl = nlpUrl; }
    public String getExerciseUrl() { return exerciseUrl; }
    public void setExerciseUrl(String exerciseUrl) { this.exerciseUrl = exerciseUrl; }
    public String getNutritionUrl() { return nutritionUrl; }
    public void setNutritionUrl(String nutritionUrl) { this.nutritionUrl = nutritionUrl; }
    public String getLifestyleUrl() { return lifestyleUrl; }
    public void setLifestyleUrl(String lifestyleUrl) { this.lifestyleUrl = lifestyleUrl; }
    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }
    public int getReadTimeoutMs() { return readTimeoutMs; }
    public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public long getRetryBackoffMs() { return retryBackoffMs; }
    public void setRetryBackoffMs(long retryBackoffMs) { this.retryBackoffMs = retryBackoffMs; }
}
