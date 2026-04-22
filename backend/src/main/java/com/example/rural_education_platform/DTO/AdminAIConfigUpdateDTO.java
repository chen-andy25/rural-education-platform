package com.example.rural_education_platform.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AdminAIConfigUpdateDTO {
    private Boolean enabled;
    private String apiUrl;
    private String model;
    private String apiKey;
}
