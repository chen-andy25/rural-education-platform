package com.example.rural_education_platform.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegisterDTO {
    @NotBlank(message = "username is required")
    private String username;
    @NotBlank(message = "password is required")
    private String password;
    @NotBlank(message = "role is required")
    private String role;
    @NotBlank(message = "name is required")
    private String name;
    private String phone;
    private String email;
}
