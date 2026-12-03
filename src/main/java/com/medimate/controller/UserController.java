package com.medimate.controller;

import com.medimate.dto.*;
import com.medimate.model.User;
import com.medimate.repository.UserRepository;
import com.medimate.service.AuthService;
import com.medimate.util.JwtUtil;
import com.medimate.util.PushNotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserRepository userRepo;
    private final AuthService authService;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;
    private final PushNotificationService pushService;

    public UserController(UserRepository userRepo, AuthService authService, PasswordEncoder encoder,
                          JwtUtil jwtUtil, PushNotificationService pushService) {
        this.userRepo = userRepo; this.authService = authService; this.encoder = encoder; this.jwtUtil = jwtUtil;
        this.pushService = pushService;
    }

    // Mobile login (name + age)
    @PostMapping("/login")
    public ResponseEntity<ApiResponse> mobileLogin(@RequestBody LoginRequest req) {
        AuthResponse res = authService.login(req);
        return ResponseEntity.ok(ApiResponse.ok("Login successful", res));
    }

    // Save FCM token
    @PostMapping("/fcm-token")
    public ResponseEntity<ApiResponse> saveFcmToken(
            @AuthenticationPrincipal UserDetails ud,
            @RequestBody FcmTokenRequest req) {
        User user = resolve(ud);
        user.setFcmToken(req.getToken());
        userRepo.save(user);
        return ResponseEntity.ok(ApiResponse.ok("FCM token saved"));
    }

    // Send a test push to the current user's saved FCM token
    @PostMapping("/test-push")
    public ResponseEntity<ApiResponse> testPush(@AuthenticationPrincipal UserDetails ud) {
        User user = resolve(ud);
        if (!pushService.isEnabled())
            throw new RuntimeException("Server push is off: firebase-service-account.json is missing or invalid");
        if (user.getFcmToken() == null || user.getFcmToken().isBlank())
            throw new RuntimeException("No device registered — enable notifications first");
        if (!pushService.sendNotification(user.getFcmToken(), "💊 MediMate test", "Notifications are working!"))
            throw new RuntimeException("Firebase rejected the push — check the server log");
        return ResponseEntity.ok(ApiResponse.ok("Test notification sent"));
    }

    // Get profile
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse> getProfile(@AuthenticationPrincipal UserDetails ud) {
        User user = resolve(ud);
        // LinkedHashMap, not Map.of — optional fields may be null
        Map<String,Object> profile = new LinkedHashMap<>();
        profile.put("id", user.getId());
        profile.put("name", user.getName());
        profile.put("email", user.getEmail() != null ? user.getEmail() : "");
        profile.put("phone", user.getPhone() != null ? user.getPhone() : "");
        profile.put("age", user.getAge());
        profile.put("role", user.getRole().name());
        profile.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : "");
        profile.put("fcmConnected", user.getFcmToken() != null && !user.getFcmToken().isBlank());
        return ResponseEntity.ok(ApiResponse.ok("OK", profile));
    }

    // Update profile
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse> updateProfile(
            @AuthenticationPrincipal UserDetails ud,
            @RequestBody Map<String, String> body) {
        User user = resolve(ud);
        String newName = body.get("name");
        boolean renamed = newName != null && !newName.isBlank() && !newName.trim().equals(user.getName());
        if (renamed) {
            if (userRepo.findByName(newName.trim()).isPresent())
                throw new RuntimeException("That name is already taken");
            user.setName(newName.trim());
        }
        if (body.containsKey("phone")) user.setPhone(body.get("phone"));
        if (body.containsKey("age")) {
            String age = body.get("age");
            user.setAge(age == null || age.isBlank() ? null : Integer.valueOf(age));
        }
        userRepo.save(user);
        // Name-only (mobile) users are identified by name in the JWT, so issue a new token on rename
        if (renamed && user.getEmail() == null)
            return ResponseEntity.ok(ApiResponse.ok("Profile updated",
                    Map.of("token", jwtUtil.generateToken(user.getName()))));
        return ResponseEntity.ok(ApiResponse.ok("Profile updated"));
    }

    // Change password
    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse> changePassword(
            @AuthenticationPrincipal UserDetails ud,
            @RequestBody Map<String, String> body) {
        User user = resolve(ud);
        String current = body.get("currentPassword");
        String newPwd  = body.get("newPassword");
        if (user.getPassword() == null || !encoder.matches(current, user.getPassword()))
            throw new RuntimeException("Current password is incorrect");
        if (newPwd == null || newPwd.length() < 6)
            throw new RuntimeException("New password must be at least 6 characters");
        user.setPassword(encoder.encode(newPwd));
        userRepo.save(user);
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully"));
    }

    // Current user info
    @GetMapping("/me")
    public ResponseEntity<ApiResponse> me(@AuthenticationPrincipal UserDetails ud) {
        User user = resolve(ud);
        return ResponseEntity.ok(ApiResponse.ok("OK",
                Map.of("id", user.getId(), "name", user.getName(),
                       "email", user.getEmail() != null ? user.getEmail() : "")));
    }

    private User resolve(UserDetails ud) {
        return userRepo.findByEmail(ud.getUsername())
                .or(() -> userRepo.findByName(ud.getUsername()))
                .orElseThrow();
    }
}
