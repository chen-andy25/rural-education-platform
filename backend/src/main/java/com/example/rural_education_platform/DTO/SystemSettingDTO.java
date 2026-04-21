package com.example.rural_education_platform.dto;

import lombok.Data;
import java.util.Date;

@Data
public class SystemSettingDTO {
    private Integer id;
    private String settingKey;
    private String settingValue;
    private Date createdAt;
    private Date updatedAt;
}
