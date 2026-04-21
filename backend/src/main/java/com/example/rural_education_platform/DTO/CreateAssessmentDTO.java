package com.example.rural_education_platform.DTO;

import lombok.Data;
import java.util.Date;

@Data
public class CreateAssessmentDTO {
    private Integer studentId;
    private Double score;
    private String comments;
    private String recommendations;
    private Date assessmentDate;
}
