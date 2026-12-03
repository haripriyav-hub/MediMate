package com.medimate.dto;

import lombok.*;

@Data @AllArgsConstructor
public class ApiResponse {
    private boolean success;
    private String message;
    private Object data;

    public static ApiResponse ok(String msg) { return new ApiResponse(true, msg, null); }
    public static ApiResponse ok(String msg, Object data) { return new ApiResponse(true, msg, data); }
    public static ApiResponse error(String msg) { return new ApiResponse(false, msg, null); }
}
