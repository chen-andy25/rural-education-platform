package com.example.rural_education_platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("resource_shares")
public class ResourceShare {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("resource_id")
    private Integer resourceId;

    @TableField("student_id")
    private Integer studentId;

    @TableField("shared_by")
    private Integer sharedBy;

    @TableField("shared_at")
    private Date sharedAt;
}
