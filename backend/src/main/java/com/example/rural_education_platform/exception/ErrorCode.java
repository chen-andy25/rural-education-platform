package com.example.rural_education_platform.exception;

import lombok.Getter;

@Getter
public enum ErrorCode {
    VALIDATION_ERROR(400, "VALIDATION_ERROR", "Validation failed"),
    FORBIDDEN(403, "FORBIDDEN", "Insufficient permissions"),
    NOT_FOUND(404, "NOT_FOUND", "Resource not found"),
    CONFLICT(409, "CONFLICT", "Resource conflict"),
    INTERNAL_ERROR(500, "INTERNAL_ERROR", "Internal server error"),

    AUTH_REQUIRED(401, "AUTH_REQUIRED", "Authentication required"),
    AUTH_INVALID_CREDENTIALS(401, "AUTH_INVALID_CREDENTIALS", "Username or password is incorrect"),
    AUTH_ACCOUNT_DISABLED(401, "AUTH_ACCOUNT_DISABLED", "Account disabled"),
    AUTH_TOKEN_EXPIRED(401, "AUTH_TOKEN_EXPIRED", "Access token expired"),
    AUTH_INVALID_TOKEN(401, "AUTH_INVALID_TOKEN", "Invalid access token"),
    AUTH_REFRESH_MISSING(401, "AUTH_REFRESH_MISSING", "Missing refresh token"),
    AUTH_REFRESH_INVALID(401, "AUTH_REFRESH_INVALID", "Invalid refresh token"),
    AUTH_REFRESH_REUSE_DETECTED(401, "AUTH_REFRESH_REUSE_DETECTED", "Refresh token reuse detected"),
    AUTH_REFRESH_EXPIRED(401, "AUTH_REFRESH_EXPIRED", "Refresh token expired");

    private final int statusCode;
    private final String code;
    private final String defaultMessage;

    ErrorCode(int statusCode, String code, String defaultMessage) {
        this.statusCode = statusCode;
        this.code = code;
        this.defaultMessage = defaultMessage;
    }
}

