package com.example.rural_education_platform.dto;

import lombok.Data;

import java.util.Date;

@Data
public class MatchDTO {
    private Integer id;
    private Integer teacherId;
    private Integer studentId;
    private String requesterType;
    private String status;
    private String requestMessage;
    private Boolean studentConfirm;
    private Boolean parentConfirm;
    private Boolean teacherConfirm;
    private Date createdAt;
    private Date updatedAt;
    private Boolean canTeacherConfirm;
    private Boolean canStudentConfirm;
    private Boolean canParentConfirm;
    private Boolean canMessage;
    private TeacherDTO teacher;
    private StudentDTO student;
}
