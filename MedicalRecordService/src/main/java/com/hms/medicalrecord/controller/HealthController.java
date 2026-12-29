package com.hms.medicalrecord.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of("service", "MedicalRecordService", "status", "UP", "timestamp", LocalDateTime.now().toString());
    }
}
