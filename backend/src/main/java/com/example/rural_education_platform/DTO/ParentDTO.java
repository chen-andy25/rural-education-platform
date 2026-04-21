package com.example.rural_education_platform.DTO;

import lombok.Data;

import java.util.Date;

@Data
public class ParentDTO {
    private Integer id;
    private Integer userId;
    private String occupation;
    private String relationship;
    private Date createdAt;
    private Date updatedAt;
    private UserDTO user;
}