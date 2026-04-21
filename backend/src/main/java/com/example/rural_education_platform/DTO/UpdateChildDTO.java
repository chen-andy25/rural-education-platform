package com.example.rural_education_platform.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UpdateChildDTO {
    private Integer age;
    private String grade;
    private String school;
    private String learningNeeds;
    private String psychologicalStatus;
}
