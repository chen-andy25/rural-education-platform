package com.example.rural_education_platform.vo.parent;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ParentReportRowVO {
    private Integer studentId;
    private String studentName;
    private Integer subjectsCount;
    private Double averageProgress;
    private String latestSubject;
    private java.util.Date latestUpdated;
    private String latestNotes;
}
