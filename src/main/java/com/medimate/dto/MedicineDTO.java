package com.medimate.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class MedicineDTO {
    private Long id;
    private String name;
    private String dosage;
    private String frequency;
    private LocalDate startDate;
    private LocalDate endDate;
    private String notes;
    private List<String> reminderTimes;  // "HH:mm" strings from frontend
}
