package com.example.rural_education_platform.DTO;

import lombok.Data;

import java.util.Date;

@Data
public class TeacherDTO {
    private Integer id;
    private Integer userId;
    private String subject;
    private String education;
    private String experience;
    private String specialties;
    private String availability;
    private String introduction;
    private Double rating;
    private Date createdAt;
    private Date updatedAt;
    private UserDTO user;
}