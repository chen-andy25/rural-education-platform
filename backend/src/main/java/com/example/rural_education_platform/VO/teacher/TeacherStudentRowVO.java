package com.example.rural_education_platform.vo.teacher;

import com.example.rural_education_platform.dto.StudentDTO;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class TeacherStudentRowVO {
    private Integer id;
    private String username;
    private String name;
    private String grade;
    private String school;
    private String psychologicalStatus;
    private String matchStatus;
    private StudentDTO student;
}
