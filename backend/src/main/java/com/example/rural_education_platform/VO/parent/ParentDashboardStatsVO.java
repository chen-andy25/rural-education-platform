package com.example.rural_education_platform.VO.parent;

import lombok.Data;

import java.util.Date;

@Data
public class ParentDashboardStatsVO {
    private Integer totalChildren;
    private Integer matchedTeachers;
    private Integer pendingMatches;
    private Integer assessmentCount;
    private Date latestAssessmentDate;
}
