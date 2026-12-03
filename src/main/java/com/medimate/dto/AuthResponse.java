package com.medimate.dto;

import lombok.*;

@Data @AllArgsConstructor
public class AuthResponse {
    private String token;
    private String name;
    private Long userId;
}
