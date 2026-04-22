package com.example.rural_education_platform.vo.parent;

import com.example.rural_education_platform.dto.StudentDTO;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ParentChildRowVO {
    private Integer id;
    private String username;
    private String name;
    private Integer age;
    private String grade;
    private String school;
    private String learningNeeds;
    private String psychologicalStatus;
    private StudentDTO student;
}
