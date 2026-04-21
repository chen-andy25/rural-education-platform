package com.example.rural_education_platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("teaching_resources")
public class TeachingResource {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("teacher_id")
    private Integer teacherId;

    private String title;

    private String type;

    private String category;

    @TableField("file_path")
    private String filePath;

    @TableField("file_size")
    private Integer fileSize;

    @TableField("created_at")
    private Date createdAt;
}
