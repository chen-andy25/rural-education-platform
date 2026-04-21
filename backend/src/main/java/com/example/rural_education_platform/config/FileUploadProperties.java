package com.example.rural_education_platform.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "file.upload")
public class FileUploadProperties {
    private String path = "uploads";
    private String urlPrefix = "/uploads/resources/"; // 访问URL前缀
    private Long maxSize = 50 * 1024 * 1024L;
    private String[] allowedTypes = {
            "image/jpeg", "image/png", "image/gif",
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "video/mp4",
            "audio/mpeg",
            "text/plain"
    };
}

