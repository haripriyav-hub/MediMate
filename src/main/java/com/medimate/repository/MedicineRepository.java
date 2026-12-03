package com.medimate.repository;

import com.medimate.model.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {
    List<Medicine> findByUserId(Long userId);
    Optional<Medicine> findByIdAndUserId(Long id, Long userId);
}
