package com.example.rural_education_platform.constancy;

public final class AUTH_CONSTANT {
    public static final String MISTAKE_PASSWORD="用户密码错误";
    public static final String USER_NOT_EXIST="该用户不存在";
    public static final String USER_EXISTED="用户已存在";
    public static final String PASSWORD_PROTECTED="******";
    public static final String ACCOUNT_DISENABLED="账户已被停用";

    //15min
    public static final Long ACCESS_TOKEN_EXPIRATION = 15 * 60 * 1000L;
    //30day
    public static final Long REFRESH_TOKEN_EXPIRATION = 30L * 24 * 60 * 60 * 1000;

}
