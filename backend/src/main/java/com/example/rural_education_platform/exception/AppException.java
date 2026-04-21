package com.example.rural_education_platform.exception;

import lombok.Getter;

@Getter
public class AppException extends RuntimeException {

    private final int statusCode;
    private final String errorCode;

    public AppException(String message, int statusCode, String errorCode) {
        super(message);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
    }

    public AppException(String message, int statusCode, String errorCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
    }

    public static AppException badRequest(String message) {
        return new AppException(message, 400, "VALIDATION_ERROR");
    }

    public static AppException unauthorized(String message, String errorCode) {
        return new AppException(message, 401, errorCode);
    }

    public static AppException forbidden(String message) {
        return new AppException(message, 403, "FORBIDDEN");
    }

    public static AppException notFound(String message) {
        return new AppException(message, 404, "NOT_FOUND");
    }

    public static AppException conflict(String message) {
        return new AppException(message, 409, "CONFLICT");
    }

    public static AppException internal(String message) {
        return new AppException(message, 500, "INTERNAL_ERROR");
    }

    public static AppException internal(String message, Throwable cause) {
        return new AppException(message, 500, "INTERNAL_ERROR", cause);
    }
}
