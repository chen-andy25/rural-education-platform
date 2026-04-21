package com.example.rural_education_platform.POJO;

import lombok.Data;

@Data
public class PageRequest {
    private Integer page;
    private Integer pageSize;
    private String keyword;
    private String role;
    private String status;
    private String type;
    private Integer teacherId;
    private Integer studentId;
}