package com.example.rural_education_platform.vo.admin;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AdminSettingsVO {
    private String platformName;
    private String aiRecommendationThreshold;
    private String moderationBadWords;
}
