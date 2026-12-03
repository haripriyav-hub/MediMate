package com.medimate.service;

import com.medimate.dto.*;
import com.medimate.model.User;
import com.medimate.repository.UserRepository;
import com.medimate.util.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepo, PasswordEncoder encoder, JwtUtil jwtUtil) {
        this.userRepo = userRepo; this.encoder = encoder; this.jwtUtil = jwtUtil;
    }

    public AuthResponse register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.getEmail()))
            throw new RuntimeException("Email already registered");
        User user = User.builder()
                .name(req.getName())
                .email(req.getEmail())
                .password(encoder.encode(req.getPassword()))
                .phone(req.getPhone())
                .build();
        user = userRepo.save(user);
        String token = jwtUtil.generateToken(user.getEmail());
        return new AuthResponse(token, user.getName(), user.getId());
    }

    public AuthResponse login(LoginRequest req) {
        // Email + password login
        if (req.getEmail() != null && req.getPassword() != null) {
            User user = userRepo.findByEmail(req.getEmail())
                    .orElseThrow(() -> new RuntimeException("Invalid credentials"));
            if (!encoder.matches(req.getPassword(), user.getPassword()))
                throw new RuntimeException("Invalid credentials");
            String token = jwtUtil.generateToken(user.getEmail());
            return new AuthResponse(token, user.getName(), user.getId());
        }
        // Name + age login (mobile flow — create account if not exists)
        if (req.getName() != null) {
            User user = userRepo.findByName(req.getName()).orElseGet(() -> {
                User newUser = User.builder()
                        .name(req.getName())
                        .age(req.getAge())
                        .build();
                return userRepo.save(newUser);
            });
            if (req.getAge() != null && !req.getAge().equals(user.getAge())) {
                user.setAge(req.getAge());
                user = userRepo.save(user);
            }
            String subject = user.getEmail() != null ? user.getEmail() : user.getName();
            String token = jwtUtil.generateToken(subject);
            return new AuthResponse(token, user.getName(), user.getId());
        }
        throw new RuntimeException("Invalid login request");
    }
}
