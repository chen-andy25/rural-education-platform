package com.example.rural_education_platform.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AIProperties {
    private boolean enabled;
    private String apiKey;
    private String apiUrl;
    private String model;
}
