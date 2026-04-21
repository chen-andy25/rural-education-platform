package com.example.rural_education_platform.dto;

import lombok.Data;

@Data
public class UserPageQueryDTO {
    private String role;
    private String keyword;
    private Boolean status;
    private Integer page;
    private Integer pageSize;
}
