package com.example.rural_education_platform.vo;

import lombok.Data;

import com.example.rural_education_platform.dto.UserDTO;

@Data
public class LoginResponseVO {
    private UserDTO user;
    private String accessToken;
    private String token;
}