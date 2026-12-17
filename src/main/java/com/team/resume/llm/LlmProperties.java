package com.team.resume.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * DeepSeek 接入配置，对应 application.properties 中的 resume.llm.*。
 */
@ConfigurationProperties(prefix = "resume.llm")
public class LlmProperties {

    private String apiKey = "";
    private String baseUrl = "https://api.deepseek.com";
    private String model = "deepseek-flash";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String resolvedApiKey() {
        return apiKey == null ? "" : apiKey.trim();
    }

    public String resolvedBaseUrl() {
        String value = baseUrl == null ? "" : baseUrl.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        String suffix = "/chat/completions";
        if (value.endsWith(suffix)) {
            value = value.substring(0, value.length() - suffix.length());
        }
        return value.isBlank() ? "https://api.deepseek.com" : value;
    }

    public String resolvedModel() {
        return model == null || model.isBlank() ? "deepseek-flash" : model.trim();
    }
}
