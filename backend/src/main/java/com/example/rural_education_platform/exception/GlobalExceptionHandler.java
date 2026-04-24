package com.example.rural_education_platform.exception;

import com.example.rural_education_platform.dto.Result;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AppException.class)
    public ResponseEntity<Result> handleAppException(AppException ex) {
        return ResponseEntity
                .status(ex.getStatusCode())
                .body(Result.fail(ex.getMessage(), ex.getErrorCode(), ex.getStatusCode()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fieldErrors", fieldErrors);
        return ResponseEntity
                .status(ErrorCode.VALIDATION_ERROR.getStatusCode())
                .body(Result.fail(
                        ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
                        ErrorCode.VALIDATION_ERROR.getCode(),
                        ErrorCode.VALIDATION_ERROR.getStatusCode()
                ).setDataAndReturn(payload));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result> handleConstraintViolationException(ConstraintViolationException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                fieldErrors.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage()));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fieldErrors", fieldErrors);
        return ResponseEntity
                .status(ErrorCode.VALIDATION_ERROR.getStatusCode())
                .body(Result.fail(
                        ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
                        ErrorCode.VALIDATION_ERROR.getCode(),
                        ErrorCode.VALIDATION_ERROR.getStatusCode()
                ).setDataAndReturn(payload));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result> handleAccessDeniedException(AccessDeniedException ex) {
        return ResponseEntity
                .status(ErrorCode.FORBIDDEN.getStatusCode())
                .body(Result.fail(
                        ErrorCode.FORBIDDEN.getDefaultMessage(),
                        ErrorCode.FORBIDDEN.getCode(),
                        ErrorCode.FORBIDDEN.getStatusCode()
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result> handleGenericException(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity
                .status(ErrorCode.INTERNAL_ERROR.getStatusCode())
                .body(Result.fail(
                        ErrorCode.INTERNAL_ERROR.getDefaultMessage(),
                        ErrorCode.INTERNAL_ERROR.getCode(),
                        ErrorCode.INTERNAL_ERROR.getStatusCode()
                ));
    }
}
