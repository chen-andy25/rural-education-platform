package com.example.rural_education_platform.VO.parent;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.Date;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ParentReportRowVO {
    private Integer id;
    private Integer studentId;
    private String studentName;
    private Double score;
    private Date assessmentDate;
    private String comments;
}
