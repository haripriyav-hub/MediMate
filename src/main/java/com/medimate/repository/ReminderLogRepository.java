package com.medimate.repository;

import com.medimate.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface ReminderLogRepository extends JpaRepository<ReminderLog, Long> {
    @Query("SELECT rl FROM ReminderLog rl JOIN FETCH rl.schedule s JOIN FETCH s.medicine m " +
           "WHERE m.user.id = :userId ORDER BY rl.sentAt DESC")
    List<ReminderLog> findByUserId(@Param("userId") Long userId);

    boolean existsByScheduleAndSentAtBetween(Schedule schedule,
                                              LocalDateTime start,
                                              LocalDateTime end);
}
