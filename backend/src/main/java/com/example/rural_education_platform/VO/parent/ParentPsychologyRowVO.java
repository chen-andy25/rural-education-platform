package com.example.rural_education_platform.vo.parent;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.Date;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ParentPsychologyRowVO {
    private Integer id;
    private Integer studentId;
    private String studentName;
    private Double score;
    private String assessorName;
    private String assessorRole;
    private String recommendations;
    private Date assessmentDate;
}
