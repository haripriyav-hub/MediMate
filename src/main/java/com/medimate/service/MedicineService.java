package com.medimate.service;

import com.medimate.dto.MedicineDTO;
import com.medimate.model.*;
import com.medimate.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MedicineService {
    private final MedicineRepository medicineRepo;
    private final ScheduleRepository scheduleRepo;
    private final UserRepository userRepo;

    public MedicineService(MedicineRepository medicineRepo, ScheduleRepository scheduleRepo,
                           UserRepository userRepo) {
        this.medicineRepo = medicineRepo; this.scheduleRepo = scheduleRepo; this.userRepo = userRepo;
    }

    public List<MedicineDTO> getAll(Long userId) {
        return medicineRepo.findByUserId(userId).stream()
                .map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public MedicineDTO create(MedicineDTO dto, Long userId) {
        User user = userRepo.findById(userId).orElseThrow();
        Medicine med = Medicine.builder()
                .user(user).name(dto.getName()).dosage(dto.getDosage())
                .frequency(dto.getFrequency()).startDate(dto.getStartDate())
                .endDate(dto.getEndDate()).notes(dto.getNotes())
                .build();
        med = medicineRepo.save(med);
        // Save reminder times as schedules
        if (dto.getReminderTimes() != null) {
            final Medicine finalMed = med;
            dto.getReminderTimes().forEach(t -> {
                Schedule s = Schedule.builder()
                        .medicine(finalMed)
                        .reminderTime(LocalTime.parse(t))
                        .build();
                scheduleRepo.save(s);
            });
        }
        return toDTO(med);
    }

    @Transactional
    public MedicineDTO update(Long id, MedicineDTO dto, Long userId) {
        Medicine med = medicineRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new RuntimeException("Medicine not found"));
        med.setName(dto.getName()); med.setDosage(dto.getDosage());
        med.setFrequency(dto.getFrequency()); med.setStartDate(dto.getStartDate());
        med.setEndDate(dto.getEndDate()); med.setNotes(dto.getNotes());
        return toDTO(medicineRepo.save(med));
    }

    public void delete(Long id, Long userId) {
        Medicine med = medicineRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new RuntimeException("Medicine not found"));
        medicineRepo.delete(med);
    }

    private MedicineDTO toDTO(Medicine m) {
        MedicineDTO dto = new MedicineDTO();
        dto.setId(m.getId()); dto.setName(m.getName()); dto.setDosage(m.getDosage());
        dto.setFrequency(m.getFrequency()); dto.setStartDate(m.getStartDate());
        dto.setEndDate(m.getEndDate()); dto.setNotes(m.getNotes());
        if (m.getSchedules() != null) {
            dto.setReminderTimes(m.getSchedules().stream()
                    .map(s -> s.getReminderTime().toString()).collect(Collectors.toList()));
        }
        return dto;
    }
}
