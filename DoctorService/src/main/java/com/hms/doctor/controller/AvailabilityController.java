package com.hms.doctor.controller;

import com.hms.doctor.dto.AvailabilityRequest;
import com.hms.doctor.model.DoctorAvailability;
import com.hms.doctor.service.DoctorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final DoctorService doctorService;

    public AvailabilityController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @PostMapping
    public ResponseEntity<List<DoctorAvailability>> createSlots(@RequestBody AvailabilityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.createAvailabilitySlots(request));
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<DoctorAvailability>> getForDoctor(
            @PathVariable Long doctorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(doctorService.getAvailabilityForDoctor(doctorId, date, status));
    }

    @GetMapping("/{slotId}")
    public ResponseEntity<DoctorAvailability> getSlot(@PathVariable Long slotId) {
        return ResponseEntity.ok(doctorService.getSlotById(slotId));
    }

    @PostMapping("/{slotId}/book")
    public ResponseEntity<DoctorAvailability> bookSlot(
            @PathVariable Long slotId,
            @RequestBody(required = false) Map<String, Long> body) {
        Long appointmentId = body != null ? body.get("appointmentId") : null;
        return ResponseEntity.ok(doctorService.bookSlot(slotId, appointmentId));
    }

    @PostMapping("/{slotId}/release")
    public ResponseEntity<DoctorAvailability> releaseSlot(@PathVariable Long slotId) {
        return ResponseEntity.ok(doctorService.releaseSlot(slotId));
    }

    @PatchMapping("/{slotId}/status")
    public ResponseEntity<DoctorAvailability> updateStatus(
            @PathVariable Long slotId, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(doctorService.updateSlotStatus(slotId, body.getOrDefault("status", "OPEN")));
    }

    @DeleteMapping("/{slotId}")
    public ResponseEntity<Void> deleteSlot(@PathVariable Long slotId) {
        doctorService.deleteSlot(slotId);
        return ResponseEntity.noContent().build();
    }
}
