package com.medimate.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class LoginRequest {
    // Support both email login and name+age (mobile) login
    private String email;
    private String password;
    private String name;
    private Integer age;
}
