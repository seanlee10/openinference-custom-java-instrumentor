package com.example.demo;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * OpenAI settings, bound from {@code openai.*} in application.yml.
 * The api-key comes from the OPENAI_API_KEY environment variable
 * (see run-demo.sh / .env); it is never hardcoded.
 */
@ConfigurationProperties(prefix = "openai")
public class OpenAiProperties {

    private String apiKey;
    private String model = "gpt-4o-mini";
    private String baseUrl = "https://api.openai.com/v1";
    private double temperature = 0.2;

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
}
