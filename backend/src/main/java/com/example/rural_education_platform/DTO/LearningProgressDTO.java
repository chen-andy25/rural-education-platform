package com.example.rural_education_platform.DTO;

import lombok.Data;
import java.util.Date;

@Data
public class LearningProgressDTO {
    private Integer id;
    private Integer studentId;
    private String subject;
    private Double progress;
    private Double targetScore;
    private String notes;
    private Date lastUpdated;
    private Date createdAt;
    private StudentDTO student;
}
