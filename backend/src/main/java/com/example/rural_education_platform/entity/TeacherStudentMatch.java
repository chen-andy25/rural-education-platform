package com.example.rural_education_platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("teacher_student_matches")
public class TeacherStudentMatch {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("teacher_id")
    private Integer teacherId;

    @TableField("student_id")
    private Integer studentId;

    @TableField("requester_type")
    private String requesterType;

    private String status;

    @TableField("request_message")
    private String requestMessage;

    @TableField("student_confirm")
    private Boolean studentConfirm;

    @TableField("parent_confirm")
    private Boolean parentConfirm;

    @TableField("teacher_confirm")
    private Boolean teacherConfirm;

    @TableField("created_at")
    private Date createdAt;

    @TableField("updated_at")
    private Date updatedAt;
}
