package com.example.rural_education_platform.dto;

import lombok.Data;
import java.util.Date;

@Data
public class ProfileUpdateDTO {
    private String name;
    private String phone;
    private String email;
    private String gender;
    private Date birthDate;
    private String qq;
    private String wechat;
    private String address;
    private String avatar;
}
