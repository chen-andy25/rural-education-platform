package com.example.rural_education_platform.VO.admin;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AdminUserRowVO {
    private Integer id;
    private String username;
    private String role;
    private String name;
    private String phone;
    private String email;
    private Boolean isEnabled;
}
