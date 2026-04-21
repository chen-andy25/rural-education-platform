package com.example.rural_education_platform.dto;

import lombok.Data;

@Data
public class CreateMatchDTO {
    private Integer teacherId;
    private Integer studentId;
    private String requestMessage;
}
