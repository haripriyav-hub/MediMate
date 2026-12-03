package com.medimate.repository;

import com.medimate.model.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalTime;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findByMedicineId(Long medicineId);

    @Query("SELECT s FROM Schedule s JOIN FETCH s.medicine m JOIN FETCH m.user u " +
           "WHERE s.reminderTime = :time AND s.active = true " +
           "AND (m.endDate IS NULL OR m.endDate >= CURRENT_DATE)")
    List<Schedule> findActiveSchedulesByTime(@Param("time") LocalTime time);
}
