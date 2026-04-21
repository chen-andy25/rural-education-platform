package com.example.rural_education_platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("auth_refresh_tokens")
public class AuthRefreshToken {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Integer userId;

    @TableField("token_hash")
    private String tokenHash;

    @TableField("family_id")
    private String familyId;

    @TableField("parent_token_id")
    private Long parentTokenId;

    @TableField("replaced_by_id")
    private Long replacedById;

    @TableField("expires_at")
    private Date expiresAt;

    @TableField("revoked_at")
    private Date revokedAt;

    @TableField("created_at")
    private Date createdAt;
}
