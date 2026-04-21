package com.example.rural_education_platform.dto;

import lombok.Data;

import java.util.Date;

@Data
public class StudentDTO {
    private Integer id;
    private Integer userId;
    private Integer age;
    private String grade;
    private String school;
    private String learningNeeds;
    private String psychologicalStatus;
    private Integer guardianId;
    private Date createdAt;
    private Date updatedAt;
    private UserDTO user;
    private UserDTO guardian;
}