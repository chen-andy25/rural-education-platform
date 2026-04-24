package com.example.rural_education_platform.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.refresh-token")
public class RefreshTokenProperties {
    private String name = "refresh_token";
    private String path = "/auth";
    private int expiresDays = 7;
    private int cleanupRetentionDays = 30;
    private String cleanupCron = "0 0 3 * * ?";
    private boolean secure = true;
    private String sameSite = "Strict";
}
