package com.example.rural_education_platform.DTO;

import lombok.Data;

import java.util.Date;

@Data
public class UserDTO {
    private Integer id;
    private String username;
    private String role;
    private String name;
    private String phone;
    private String email;
    private String gender;
    private Date birthDate;
    private String qq;
    private String wechat;
    private String address;
    private String avatar;
    private Boolean isEnabled;
    private Date createdAt;
    private Date updatedAt;
}