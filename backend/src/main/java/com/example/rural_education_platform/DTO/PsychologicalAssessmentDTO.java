package com.example.rural_education_platform.DTO;

import lombok.Data;
import java.util.Date;

@Data
public class PsychologicalAssessmentDTO {
    private Integer id;
    private Integer studentId;
    private Integer assessorId;
    private Double score;
    private String comments;
    private String recommendations;
    private Date assessmentDate;
    private Date createdAt;
    private Date updatedAt;
    private StudentDTO student;
    private UserDTO assessor;
}
