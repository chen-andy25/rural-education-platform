package com.example.rural_education_platform.dto;

import lombok.Data;

import java.util.Date;

@Data
public class ResourceShareDTO {
    private Integer id;
    private Integer resourceId;
    private Integer studentId;
    private Integer sharedBy;
    private Date sharedAt;
    private ResourceDTO resource;
    private StudentDTO student;
    private UserDTO sharedByUser;
}