package com.medimate.controller;

import com.medimate.dto.ApiResponse;
import com.medimate.model.*;
import com.medimate.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final MedicineRepository medicineRepo;
    private final ScheduleRepository scheduleRepo;
    private final ReminderLogRepository logRepo;
    private final UserRepository userRepo;

    public DashboardController(MedicineRepository medicineRepo, ScheduleRepository scheduleRepo,
                                ReminderLogRepository logRepo, UserRepository userRepo) {
        this.medicineRepo = medicineRepo; this.scheduleRepo = scheduleRepo;
        this.logRepo = logRepo; this.userRepo = userRepo;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getDashboard(@AuthenticationPrincipal UserDetails ud) {
        Long userId = resolveUserId(ud);
        User user = userRepo.findById(userId).orElseThrow();

        LocalDate today = LocalDate.now();
        LocalTime nowTime = LocalTime.now().withSecond(0).withNano(0);
        String todayDay = today.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH).toUpperCase().substring(0,3);

        List<Medicine> allMeds = medicineRepo.findByUserId(userId);

        // ── Active medicines ──────────────────────────────────────────────────
        List<Medicine> activeMeds = allMeds.stream()
                .filter(m -> (m.getStartDate() == null || !m.getStartDate().isAfter(today))
                          && (m.getEndDate() == null || !m.getEndDate().isBefore(today)))
                .collect(Collectors.toList());

        // ── Today's schedule ──────────────────────────────────────────────────
        List<Map<String,Object>> todaySchedule = new ArrayList<>();
        for (Medicine m : activeMeds) {
            if (m.getSchedules() == null) continue;
            for (Schedule s : m.getSchedules()) {
                if (!s.getActive()) continue;
                if (!s.getDaysOfWeek().isBlank()) {
                    boolean dayMatch = Arrays.stream(s.getDaysOfWeek().split(","))
                            .anyMatch(d -> d.trim().equalsIgnoreCase(todayDay));
                    if (!dayMatch) continue;
                }
                Map<String,Object> entry = new LinkedHashMap<>();
                entry.put("scheduleId", s.getId());
                entry.put("medicineName", m.getName());
                entry.put("dosage", m.getDosage());
                entry.put("reminderTime", s.getReminderTime().toString());
                boolean isPast = s.getReminderTime().isBefore(nowTime);
                boolean isNow  = Math.abs(Duration.between(s.getReminderTime(), nowTime).toMinutes()) <= 5;
                entry.put("status", isNow ? "NOW" : isPast ? "SENT" : "UPCOMING");
                todaySchedule.add(entry);
            }
        }
        todaySchedule.sort(Comparator.comparing(e -> e.get("reminderTime").toString()));

        // ── Next dose ─────────────────────────────────────────────────────────
        Map<String,Object> nextDose = todaySchedule.stream()
                .filter(e -> "UPCOMING".equals(e.get("status")) || "NOW".equals(e.get("status")))
                .findFirst().orElse(null);

        // ── Weekly adherence ──────────────────────────────────────────────────
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        List<ReminderLog> weekLogs = logRepo.findByUserId(userId).stream()
                .filter(l -> l.getSentAt().isAfter(weekAgo))
                .collect(Collectors.toList());
        long sent   = weekLogs.stream().filter(l -> l.getStatus() == ReminderLog.Status.SENT).count();
        long failed = weekLogs.stream().filter(l -> l.getStatus() == ReminderLog.Status.FAILED).count();
        long total  = sent + failed;
        int adherencePct = total == 0 ? 100 : (int) ((sent * 100) / total);

        // ── Weekly bar chart data (last 7 days) ───────────────────────────────
        List<Map<String,Object>> weeklyBar = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            final LocalDate fd = day;
            long daySent = weekLogs.stream()
                    .filter(l -> l.getSentAt().toLocalDate().equals(fd)
                              && l.getStatus() == ReminderLog.Status.SENT).count();
            long dayTotal = weekLogs.stream()
                    .filter(l -> l.getSentAt().toLocalDate().equals(fd)).count();
            Map<String,Object> bar = new LinkedHashMap<>();
            bar.put("day", day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            bar.put("sent", daySent);
            bar.put("total", dayTotal);
            bar.put("pct", dayTotal == 0 ? 0 : (int)((daySent * 100) / dayTotal));
            weeklyBar.add(bar);
        }

        // ── Medicine-wise adherence ───────────────────────────────────────────
        List<Map<String,Object>> medAdherence = new ArrayList<>();
        for (Medicine m : activeMeds) {
            if (m.getSchedules() == null) continue;
            for (Schedule s : m.getSchedules()) {
                long mSent  = weekLogs.stream().filter(l -> l.getSchedule().getId().equals(s.getId())
                        && l.getStatus() == ReminderLog.Status.SENT).count();
                long mTotal = weekLogs.stream().filter(l -> l.getSchedule().getId().equals(s.getId())).count();
                Map<String,Object> ma = new LinkedHashMap<>();
                ma.put("medicineName", m.getName());
                ma.put("dosage", m.getDosage());
                ma.put("pct", mTotal == 0 ? 0 : (int)((mSent * 100) / mTotal));
                medAdherence.add(ma);
            }
        }

        // ── Recent alerts (last 5 logs) ───────────────────────────────────────
        List<Map<String,Object>> recentAlerts = logRepo.findByUserId(userId).stream()
                .limit(5)
                .map(l -> {
                    Map<String,Object> a = new LinkedHashMap<>();
                    a.put("medicineName", l.getSchedule().getMedicine().getName());
                    a.put("sentAt", l.getSentAt().toString());
                    a.put("status", l.getStatus().name());
                    a.put("channel", l.getChannel());
                    return a;
                }).collect(Collectors.toList());

        // ── Assemble response ─────────────────────────────────────────────────
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("userName", user.getName());
        data.put("activeMedicineCount", activeMeds.size());
        data.put("todaySchedule", todaySchedule);
        data.put("nextDose", nextDose);
        data.put("weeklyAdherencePct", adherencePct);
        data.put("weeklyBar", weeklyBar);
        data.put("medicineAdherence", medAdherence);
        data.put("recentAlerts", recentAlerts);
        data.put("fcmConnected", user.getFcmToken() != null && !user.getFcmToken().isBlank());

        return ResponseEntity.ok(ApiResponse.ok("OK", data));
    }

    private Long resolveUserId(UserDetails ud) {
        return userRepo.findByEmail(ud.getUsername())
                .or(() -> userRepo.findByName(ud.getUsername()))
                .orElseThrow().getId();
    }
}
