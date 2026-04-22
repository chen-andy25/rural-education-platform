package com.example.rural_education_platform.vo.teacher;

import lombok.Data;

import java.util.Map;

@Data
public class TeacherDashboardStatsVO {
    private Integer totalStudents;
    private Integer matchedStudents;
    private Integer pendingMatches;
    private Integer completedAssessments;
    private Integer resourcesCount;
    private Integer unreadMessages;
    private Map<String, Integer> subjectDistribution;
}
