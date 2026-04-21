package com.example.rural_education_platform.vo;

import lombok.Data;
import java.util.Date;

@Data
public class RecentActivityVO {
    private Integer id;
    private String type;
    private String title;
    private String description;
    private Date createdAt;
}
