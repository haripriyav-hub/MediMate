package com.medimate.controller;

import com.medimate.dto.ApiResponse;
import com.medimate.model.User;
import com.medimate.repository.UserRepository;
import com.medimate.service.ReminderLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/logs")
public class ReminderLogController {
    private final ReminderLogService logService;
    private final UserRepository userRepo;

    public ReminderLogController(ReminderLogService logService, UserRepository userRepo) {
        this.logService = logService; this.userRepo = userRepo;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getLogs(@AuthenticationPrincipal UserDetails ud) {
        Long userId = userRepo.findByEmail(ud.getUsername())
                .or(() -> userRepo.findByName(ud.getUsername()))
                .orElseThrow().getId();
        List<Map<String,Object>> logs = logService.getLogsForUser(userId).stream().map(l -> {
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("medicineName", l.getSchedule().getMedicine().getName());
            m.put("dosage", l.getSchedule().getMedicine().getDosage());
            m.put("reminderTime", l.getSchedule().getReminderTime().toString());
            m.put("sentAt", l.getSentAt().toString());
            m.put("status", l.getStatus().name());
            m.put("channel", l.getChannel());
            m.put("errorMessage", l.getErrorMessage());
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("OK", logs));
    }
}
