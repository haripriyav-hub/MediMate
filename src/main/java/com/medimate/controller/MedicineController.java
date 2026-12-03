package com.medimate.controller;

import com.medimate.dto.*;
import com.medimate.model.User;
import com.medimate.repository.UserRepository;
import com.medimate.service.MedicineService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/medicines")
public class MedicineController {
    private final MedicineService medicineService;
    private final UserRepository userRepo;

    public MedicineController(MedicineService medicineService, UserRepository userRepo) {
        this.medicineService = medicineService; this.userRepo = userRepo;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getAll(@AuthenticationPrincipal UserDetails ud) {
        List<MedicineDTO> list = medicineService.getAll(userId(ud));
        return ResponseEntity.ok(ApiResponse.ok("OK", list));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> create(@RequestBody MedicineDTO dto,
                                              @AuthenticationPrincipal UserDetails ud) {
        MedicineDTO created = medicineService.create(dto, userId(ud));
        return ResponseEntity.status(201).body(ApiResponse.ok("Medicine added", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> update(@PathVariable Long id, @RequestBody MedicineDTO dto,
                                              @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(ApiResponse.ok("Updated", medicineService.update(id, dto, userId(ud))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> delete(@PathVariable Long id,
                                              @AuthenticationPrincipal UserDetails ud) {
        medicineService.delete(id, userId(ud));
        return ResponseEntity.ok(ApiResponse.ok("Deleted"));
    }

    private Long userId(UserDetails ud) {
        return userRepo.findByEmail(ud.getUsername())
                .or(() -> userRepo.findByName(ud.getUsername()))
                .orElseThrow().getId();
    }
}
