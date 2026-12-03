package com.medimate.service;

import com.medimate.model.*;
import com.medimate.repository.*;
import com.medimate.util.PushNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.*;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class ReminderService {
    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);
    private final ScheduleRepository scheduleRepo;
    private final ReminderLogRepository logRepo;
    private final PushNotificationService pushService;
    private final ReminderLogService logService;

    public ReminderService(ScheduleRepository scheduleRepo, ReminderLogRepository logRepo,
                           PushNotificationService pushService, ReminderLogService logService) {
        this.scheduleRepo = scheduleRepo; this.logRepo = logRepo;
        this.pushService = pushService; this.logService = logService;
    }

    @Scheduled(cron = "0 * * * * *")
    public void sendReminders() {
        LocalTime now = LocalTime.now().withSecond(0).withNano(0);
        LocalDate today = LocalDate.now();
        String todayDay = today.getDayOfWeek()
                .getDisplayName(TextStyle.SHORT, Locale.ENGLISH).toUpperCase().substring(0,3);

        List<Schedule> due = scheduleRepo.findActiveSchedulesByTime(now);
        log.info("Reminder tick {} — {} candidate schedules", now, due.size());

        for (Schedule s : due) {
            // ── Day-of-week check ──────────────────────────────────────────────
            if (!s.getDaysOfWeek().isBlank()) {
                boolean dayMatch = Arrays.stream(s.getDaysOfWeek().split(","))
                        .anyMatch(d -> d.trim().equalsIgnoreCase(todayDay));
                if (!dayMatch) continue;
            }

            // ── Duplicate prevention: already sent in this minute? ─────────────
            LocalDateTime windowStart = LocalDateTime.of(today, now);
            LocalDateTime windowEnd   = windowStart.plusMinutes(1);
            boolean alreadySent = logRepo.existsByScheduleAndSentAtBetween(s, windowStart, windowEnd);
            if (alreadySent) {
                log.debug("Already sent schedule {} at {} — skipping", s.getId(), now);
                continue;
            }

            Medicine m = s.getMedicine();
            User user  = m.getUser();
            String title = "💊 Time for " + m.getName();
            String body  = m.getDosage() != null
                    ? "Take " + m.getDosage() + " now" : "Take your medicine now";

            boolean sent = pushService.sendNotification(user.getFcmToken(), title, body);
            logService.log(s, sent, sent ? null : "FCM send failed");
            log.info("Reminder {} for user {} — {}", m.getName(), user.getName(), sent ? "SENT" : "FAILED");
        }
    }
}
