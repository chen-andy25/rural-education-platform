package com.example.rural_education_platform.vo;
//com.example.rural_education_platform.dto.StudentDTO

import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.TeacherDTO;
import lombok.Data;
import java.util.Date;

@Data
public class AIRecommendationVO {
    private Integer id;
    private Integer studentId;
    private Integer recommendedTeacherId;
    private Double matchScore;
    private String reason;
    private Date createdAt;
    private Integer matchId;
    private String matchStatus;
    private Boolean canCreateMatch;
    private StudentDTO student;
    private TeacherDTO teacher;
}
