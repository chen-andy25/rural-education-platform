package com.example.rural_education_platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("learning_progress")
public class LearningProgress {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("student_id")
    private Integer studentId;

    private String subject;

    private Double progress;

    @TableField("target_score")
    private Double targetScore;

    private String notes;

    @TableField("last_updated")
    private Date lastUpdated;

    @TableField("created_at")
    private Date createdAt;
}
