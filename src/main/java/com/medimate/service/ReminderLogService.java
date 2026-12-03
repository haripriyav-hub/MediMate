package com.medimate.service;

import com.medimate.model.*;
import com.medimate.repository.ReminderLogRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ReminderLogService {
    private final ReminderLogRepository repo;
    public ReminderLogService(ReminderLogRepository repo) { this.repo = repo; }

    public void log(Schedule schedule, boolean success, String error) {
        ReminderLog entry = ReminderLog.builder()
                .schedule(schedule)
                .status(success ? ReminderLog.Status.SENT : ReminderLog.Status.FAILED)
                .errorMessage(error)
                .build();
        repo.save(entry);
    }

    public List<ReminderLog> getLogsForUser(Long userId) {
        return repo.findByUserId(userId);
    }
}
