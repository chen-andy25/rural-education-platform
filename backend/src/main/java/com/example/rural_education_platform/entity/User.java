package com.example.rural_education_platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("users")
public class User {
    @TableId(type = IdType.AUTO)
    private Integer id;

    private String username;

    @TableField("password_hash")
    private String passwordHash;

    private String role;

    private String name;

    private String phone;

    private String email;

    private String gender;

    @TableField("birth_date")
    private Date birthDate;

    private String qq;

    private String wechat;

    private String address;

    private String avatar;

    @TableField("is_enabled")
    private Boolean isEnabled;

    @TableField("created_at")
    private Date createdAt;

    @TableField("updated_at")
    private Date updatedAt;
}
