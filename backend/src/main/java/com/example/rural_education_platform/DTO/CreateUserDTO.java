package com.example.rural_education_platform.DTO;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;
import java.util.Date;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CreateUserDTO {
    private String username;
    private String password;
    private String role;
    private String name;
    private String phone;
    private String email;
    private String gender;
    private Date birthDate;
    private Integer isEnabled;
}
