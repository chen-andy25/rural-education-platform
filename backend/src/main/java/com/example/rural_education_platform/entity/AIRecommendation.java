package com.example.rural_education_platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("ai_recommendations")
public class AIRecommendation {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("student_id")
    private Integer studentId;

    @TableField("recommended_teacher_id")
    private Integer recommendedTeacherId;

    @TableField("match_score")
    private Double matchScore;

    private String reason;

    @TableField("created_at")
    private Date createdAt;
}
