package com.example.rural_education_platform.VO;

import lombok.Data;

import com.example.rural_education_platform.DTO.UserDTO;

@Data
public class LoginResponseVO {
    private UserDTO user;
    private String accessToken;
    private String token;
}