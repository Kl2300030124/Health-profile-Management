package com.hms.patient.service;

import com.hms.patient.client.HistoryAggregationClient;
import com.hms.patient.dto.HistoryEventRequest;
import com.hms.patient.dto.PatientHistoryResponse;
import com.hms.patient.dto.PatientRequest;
import com.hms.patient.exception.ApiException;
import com.hms.patient.model.Patient;
import com.hms.patient.model.PatientHistoryEvent;
import com.hms.patient.repository.PatientHistoryEventRepository;
import com.hms.patient.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientHistoryEventRepository historyRepository;
    private final HistoryAggregationClient historyClient;

    public PatientService(PatientRepository patientRepository,
                          PatientHistoryEventRepository historyRepository,
                          HistoryAggregationClient historyClient) {
        this.patientRepository = patientRepository;
        this.historyRepository = historyRepository;
        this.historyClient = historyClient;
    }

    @Transactional
    public Patient createPatient(PatientRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (isBlank(req.getFirstName())) errors.put("firstName", "First name is required");
        if (isBlank(req.getLastName())) errors.put("lastName", "Last name is required");
        if (isBlank(req.getEmail()) || !req.getEmail().contains("@")) errors.put("email", "Valid email is required");
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        String email = req.getEmail().trim().toLowerCase();
        if (patientRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(409, "Patient already exists with email: " + email);
        }

        Patient p = new Patient();
        p.setUserId(req.getUserId());
        p.setPatientCode("PAT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        p.setFirstName(req.getFirstName().trim());
        p.setLastName(req.getLastName().trim());
        p.setEmail(email);
        p.setPhone(req.getPhone());
        p.setDateOfBirth(req.getDateOfBirth());
        p.setGender(req.getGender());
        p.setBloodGroup(req.getBloodGroup());
        p.setAddress(req.getAddress());
        p.setEmergencyContactName(req.getEmergencyContactName());
        p.setEmergencyContactPhone(req.getEmergencyContactPhone());
        p.setAllergies(req.getAllergies());
        p.setMedicalNotes(req.getMedicalNotes());
        p.setActive(true);
        Patient saved = patientRepository.save(p);

        recordInternalEvent(saved.getId(), "REGISTRATION", saved.getId(),
                "Patient Registered", "Patient profile " + saved.getPatientCode() + " created.", "SYSTEM");

        return saved;
    }

    public List<Patient> getAllPatients(String query) {
        if (isBlank(query)) {
            return patientRepository.findAll();
        }
        return patientRepository.search(query.trim());
    }

    public Patient getPatientById(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Patient not found with id: " + id));
    }

    public Patient getPatientByUserId(Long userId) {
        return patientRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(404, "Patient not found for userId: " + userId));
    }

    public Patient getPatientByEmail(String email) {
        return patientRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(404, "Patient not found for email: " + email));
    }

    @Transactional
    public Patient updatePatient(Long id, PatientRequest req) {
        Patient p = getPatientById(id);
        if (!isBlank(req.getFirstName())) p.setFirstName(req.getFirstName().trim());
        if (!isBlank(req.getLastName())) p.setLastName(req.getLastName().trim());
        if (req.getPhone() != null) p.setPhone(req.getPhone());
        if (req.getDateOfBirth() != null) p.setDateOfBirth(req.getDateOfBirth());
        if (req.getGender() != null) p.setGender(req.getGender());
        if (req.getBloodGroup() != null) p.setBloodGroup(req.getBloodGroup());
        if (req.getAddress() != null) p.setAddress(req.getAddress());
        if (req.getEmergencyContactName() != null) p.setEmergencyContactName(req.getEmergencyContactName());
        if (req.getEmergencyContactPhone() != null) p.setEmergencyContactPhone(req.getEmergencyContactPhone());
        if (req.getAllergies() != null) p.setAllergies(req.getAllergies());
        if (req.getMedicalNotes() != null) p.setMedicalNotes(req.getMedicalNotes());
        return patientRepository.save(p);
    }

    @Transactional
    public void deactivatePatient(Long id) {
        Patient p = getPatientById(id);
        p.setActive(false);
        patientRepository.save(p);
    }

    @Transactional
    public PatientHistoryEvent addHistoryEvent(Long patientId, HistoryEventRequest req) {
        getPatientById(patientId);
        if (isBlank(req.getEventType()) || isBlank(req.getTitle())) {
            throw new ApiException(400, "eventType and title are required");
        }
        PatientHistoryEvent event = new PatientHistoryEvent();
        event.setPatientId(patientId);
        event.setEventType(req.getEventType().trim().toUpperCase());
        event.setReferenceId(req.getReferenceId());
        event.setTitle(req.getTitle().trim());
        event.setSummary(req.getSummary());
        event.setRecordedByRole(req.getRecordedByRole() != null ? req.getRecordedByRole() : "SYSTEM");
        event.setEventTimestamp(req.getEventTimestamp() != null ? req.getEventTimestamp() : LocalDateTime.now());
        return historyRepository.save(event);
    }

    public List<PatientHistoryEvent> getHistoryTimeline(Long patientId) {
        getPatientById(patientId);
        return historyRepository.findByPatientIdOrderByEventTimestampDesc(patientId);
    }

    public PatientHistoryResponse getFullPatientHistory(Long patientId) {
        Patient patient = getPatientById(patientId);
        List<PatientHistoryEvent> timeline = historyRepository.findByPatientIdOrderByEventTimestampDesc(patientId);
        List<Map<String, Object>> appointments = historyClient.fetchAppointments(patientId);
        List<Map<String, Object>> medicalRecords = historyClient.fetchMedicalRecords(patientId);
        List<Map<String, Object>> prescriptions = historyClient.fetchPrescriptions(patientId);
        List<Map<String, Object>> bills = historyClient.fetchBills(patientId);
        return new PatientHistoryResponse(patient, timeline, appointments, medicalRecords, prescriptions, bills);
    }

    private void recordInternalEvent(Long patientId, String type, Long refId, String title, String summary, String role) {
        PatientHistoryEvent event = new PatientHistoryEvent();
        event.setPatientId(patientId);
        event.setEventType(type);
        event.setReferenceId(refId);
        event.setTitle(title);
        event.setSummary(summary);
        event.setRecordedByRole(role);
        event.setEventTimestamp(LocalDateTime.now());
        historyRepository.save(event);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
