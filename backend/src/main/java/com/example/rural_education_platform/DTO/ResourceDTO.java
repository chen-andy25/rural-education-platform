package com.example.rural_education_platform.DTO;

import lombok.Data;

import java.util.Date;

@Data
public class ResourceDTO {
    private Integer id;
    private Integer teacherId;
    private String title;
    private String type;
    private String category;
    private String filePath;
    private Integer fileSize;
    private Date createdAt;
    private TeacherDTO teacher;
}