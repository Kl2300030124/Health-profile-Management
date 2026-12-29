package com.hms.patient.controller;

import com.hms.patient.dto.HistoryEventRequest;
import com.hms.patient.dto.PatientHistoryResponse;
import com.hms.patient.dto.PatientRequest;
import com.hms.patient.model.Patient;
import com.hms.patient.model.PatientHistoryEvent;
import com.hms.patient.service.PatientService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    public ResponseEntity<Patient> createPatient(@RequestBody PatientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.createPatient(request));
    }

    @GetMapping
    public ResponseEntity<List<Patient>> listPatients(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(patientService.getAllPatients(q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Patient> getById(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.getPatientById(id));
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<Patient> getByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(patientService.getPatientByUserId(userId));
    }

    @GetMapping("/by-email")
    public ResponseEntity<Patient> getByEmail(@RequestParam String email) {
        return ResponseEntity.ok(patientService.getPatientByEmail(email));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Patient> updatePatient(@PathVariable Long id, @RequestBody PatientRequest request) {
        return ResponseEntity.ok(patientService.updatePatient(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivatePatient(@PathVariable Long id) {
        patientService.deactivatePatient(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/history/events")
    public ResponseEntity<PatientHistoryEvent> addHistoryEvent(
            @PathVariable Long id, @RequestBody HistoryEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.addHistoryEvent(id, request));
    }

    @GetMapping("/{id}/history/events")
    public ResponseEntity<List<PatientHistoryEvent>> getHistoryEvents(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.getHistoryTimeline(id));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<PatientHistoryResponse> getFullHistory(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.getFullPatientHistory(id));
    }
}
