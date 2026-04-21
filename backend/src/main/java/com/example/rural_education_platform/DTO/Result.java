package com.example.rural_education_platform.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Result {
    private Boolean success;
    private String status;
    private Object data;
    private String message;
    private String error;
    private Integer statusCode;
    private Long total;

    public static Result ok(){
        return new Result(true, "success", null, "OK", null, 200, null);
    }

    public static Result ok(Object data){
        return new Result(true, "success", data, "OK", null, 200, null);
    }

    public static Result fail(String errorMsg){
        return fail(errorMsg, "BAD_REQUEST", 400);
    }
    public static Result ok(List<?> data, Long total){
        return new Result(true, "success", data, "OK", null, 200, total);
    }

    public static Result ok(Object data, String message) {
        return new Result(true, "success", data, message, null, 200, null);
    }

    public static Result fail(String message, String errorCode, Integer statusCode) {
        return new Result(false, "error", null, message, errorCode, statusCode, null);
    }

    public Result setDataAndReturn(Object value) {
        this.data = value;
        return this;
    }
}
