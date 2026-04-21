package com.example.rural_education_platform.VO;
//com.example.rural_education_platform.DTO.StudentDTO

import com.example.rural_education_platform.DTO.StudentDTO;
import com.example.rural_education_platform.DTO.TeacherDTO;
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
    private StudentDTO student;
    private TeacherDTO teacher;
}
