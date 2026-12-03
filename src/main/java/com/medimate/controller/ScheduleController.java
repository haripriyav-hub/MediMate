package com.medimate.controller;

import com.medimate.dto.ApiResponse;
import com.medimate.model.Schedule;
import com.medimate.repository.*;
import com.medimate.model.Medicine;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/schedules")
public class ScheduleController {
    private final ScheduleRepository scheduleRepo;
    private final MedicineRepository medicineRepo;
    private final UserRepository userRepo;

    public ScheduleController(ScheduleRepository scheduleRepo, MedicineRepository medicineRepo,
                               UserRepository userRepo) {
        this.scheduleRepo = scheduleRepo; this.medicineRepo = medicineRepo; this.userRepo = userRepo;
    }

    @GetMapping("/{medicineId}")
    public ResponseEntity<ApiResponse> getByMedicine(@PathVariable Long medicineId,
                                                      @AuthenticationPrincipal UserDetails ud) {
        Long userId = resolveUserId(ud);
        medicineRepo.findByIdAndUserId(medicineId, userId)
                .orElseThrow(() -> new RuntimeException("Medicine not found"));
        return ResponseEntity.ok(ApiResponse.ok("OK", scheduleRepo.findByMedicineId(medicineId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> create(@RequestBody Map<String, Object> body,
                                               @AuthenticationPrincipal UserDetails ud) {
        Long userId = resolveUserId(ud);
        Long medicineId = Long.valueOf(body.get("medicineId").toString());
        Medicine med = medicineRepo.findByIdAndUserId(medicineId, userId)
                .orElseThrow(() -> new RuntimeException("Medicine not found"));
        Schedule s = Schedule.builder()
                .medicine(med)
                .reminderTime(LocalTime.parse(body.get("reminderTime").toString()))
                .daysOfWeek(body.getOrDefault("daysOfWeek", "").toString())
                .active(true)
                .build();
        return ResponseEntity.status(201).body(ApiResponse.ok("Schedule created", scheduleRepo.save(s)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> update(@PathVariable Long id,
                                               @RequestBody Map<String, Object> body,
                                               @AuthenticationPrincipal UserDetails ud) {
        Long userId = resolveUserId(ud);
        Schedule s = scheduleRepo.findById(id)
                .filter(sc -> sc.getMedicine().getUser().getId().equals(userId))
                .orElseThrow(() -> new RuntimeException("Schedule not found"));
        if (body.containsKey("reminderTime")) s.setReminderTime(LocalTime.parse(body.get("reminderTime").toString()));
        if (body.containsKey("daysOfWeek"))  s.setDaysOfWeek(body.get("daysOfWeek").toString());
        if (body.containsKey("active"))       s.setActive(Boolean.valueOf(body.get("active").toString()));
        return ResponseEntity.ok(ApiResponse.ok("Updated", scheduleRepo.save(s)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> delete(@PathVariable Long id,
                                               @AuthenticationPrincipal UserDetails ud) {
        Long userId = resolveUserId(ud);
        Schedule s = scheduleRepo.findById(id)
                .filter(sc -> sc.getMedicine().getUser().getId().equals(userId))
                .orElseThrow(() -> new RuntimeException("Schedule not found"));
        scheduleRepo.delete(s);
        return ResponseEntity.ok(ApiResponse.ok("Deleted"));
    }

    private Long resolveUserId(UserDetails ud) {
        return userRepo.findByEmail(ud.getUsername())
                .or(() -> userRepo.findByName(ud.getUsername()))
                .orElseThrow().getId();
    }
}
