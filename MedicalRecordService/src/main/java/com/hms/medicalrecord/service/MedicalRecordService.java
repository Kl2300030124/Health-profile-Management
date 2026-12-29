package com.hms.medicalrecord.service;

import com.hms.medicalrecord.client.DownstreamClient;
import com.hms.medicalrecord.dto.MedicalRecordRequest;
import com.hms.medicalrecord.exception.ApiException;
import com.hms.medicalrecord.model.MedicalRecord;
import com.hms.medicalrecord.repository.MedicalRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class MedicalRecordService {

    private final MedicalRecordRepository recordRepository;
    private final DownstreamClient downstreamClient;

    public MedicalRecordService(MedicalRecordRepository recordRepository, DownstreamClient downstreamClient) {
        this.recordRepository = recordRepository;
        this.downstreamClient = downstreamClient;
    }

    @Transactional
    public MedicalRecord createRecord(MedicalRecordRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.getPatientId() == null) errors.put("patientId", "patientId is required");
        if (req.getDoctorId() == null) errors.put("doctorId", "doctorId is required");
        if (isBlank(req.getChiefComplaint())) errors.put("chiefComplaint", "chiefComplaint is required");
        if (isBlank(req.getDiagnosis())) errors.put("diagnosis", "diagnosis is required");
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        MedicalRecord r = new MedicalRecord();
        r.setRecordNumber("EMR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        r.setPatientId(req.getPatientId());
        r.setDoctorId(req.getDoctorId());
        r.setAppointmentId(req.getAppointmentId());
        r.setVisitDate(req.getVisitDate() != null ? req.getVisitDate() : LocalDate.now());
        r.setChiefComplaint(req.getChiefComplaint().trim());
        r.setSymptoms(req.getSymptoms());
        r.setDiagnosis(req.getDiagnosis().trim());
        r.setVitalSigns(req.getVitalSigns());
        r.setTreatmentPlan(req.getTreatmentPlan());
        r.setLabNotes(req.getLabNotes());
        r.setFollowUpDate(req.getFollowUpDate());
        r.setFollowUpInstructions(req.getFollowUpInstructions());

        MedicalRecord saved = recordRepository.save(r);
        downstreamClient.recordEmrHistory(saved);
        return saved;
    }

    public MedicalRecord getById(Long id) {
        return recordRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Medical record not found with id: " + id));
    }

    public List<MedicalRecord> getAll() {
        return recordRepository.findAll();
    }

    public List<MedicalRecord> getByPatient(Long patientId) {
        return recordRepository.findByPatientIdOrderByVisitDateDesc(patientId);
    }

    public List<MedicalRecord> getByDoctor(Long doctorId) {
        return recordRepository.findByDoctorIdOrderByVisitDateDesc(doctorId);
    }

    public MedicalRecord getByAppointment(Long appointmentId) {
        return recordRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new ApiException(404, "Medical record not found for appointmentId: " + appointmentId));
    }

    @Transactional
    public MedicalRecord updateRecord(Long id, MedicalRecordRequest req) {
        MedicalRecord r = getById(id);
        if (!isBlank(req.getChiefComplaint())) r.setChiefComplaint(req.getChiefComplaint().trim());
        if (req.getSymptoms() != null) r.setSymptoms(req.getSymptoms());
        if (!isBlank(req.getDiagnosis())) r.setDiagnosis(req.getDiagnosis().trim());
        if (req.getVitalSigns() != null) r.setVitalSigns(req.getVitalSigns());
        if (req.getTreatmentPlan() != null) r.setTreatmentPlan(req.getTreatmentPlan());
        if (req.getLabNotes() != null) r.setLabNotes(req.getLabNotes());
        if (req.getFollowUpDate() != null) r.setFollowUpDate(req.getFollowUpDate());
        if (req.getFollowUpInstructions() != null) r.setFollowUpInstructions(req.getFollowUpInstructions());
        return recordRepository.save(r);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
