package com.example.rural_education_platform.exception;

import lombok.Getter;

@Getter
public class AppException extends RuntimeException {

    private final int statusCode;
    private final String errorCode;

    public AppException(String message, ErrorCode errorCode) {
        this(message, errorCode.getStatusCode(), errorCode.getCode());
    }

    public AppException(String message, ErrorCode errorCode, Throwable cause) {
        this(message, errorCode.getStatusCode(), errorCode.getCode(), cause);
    }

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
        return new AppException(message, ErrorCode.VALIDATION_ERROR);
    }

    public static AppException unauthorized(String message, String errorCode) {
        return new AppException(message, 401, errorCode);
    }

    public static AppException unauthorized(ErrorCode errorCode) {
        return new AppException(errorCode.getDefaultMessage(), errorCode);
    }

    public static AppException unauthorized(String message, ErrorCode errorCode) {
        return new AppException(message, errorCode);
    }

    public static AppException forbidden(String message) {
        return new AppException(message, ErrorCode.FORBIDDEN);
    }

    public static AppException notFound(String message) {
        return new AppException(message, ErrorCode.NOT_FOUND);
    }

    public static AppException conflict(String message) {
        return new AppException(message, ErrorCode.CONFLICT);
    }

    public static AppException internal(String message) {
        return new AppException(message, ErrorCode.INTERNAL_ERROR);
    }

    public static AppException internal(String message, Throwable cause) {
        return new AppException(message, ErrorCode.INTERNAL_ERROR, cause);
    }
}
