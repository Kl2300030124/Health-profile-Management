package com.hms.medicalrecord.service;

import com.hms.medicalrecord.client.DownstreamClient;
import com.hms.medicalrecord.dto.PrescriptionRequest;
import com.hms.medicalrecord.exception.ApiException;
import com.hms.medicalrecord.model.MedicalRecord;
import com.hms.medicalrecord.model.Prescription;
import com.hms.medicalrecord.model.PrescriptionItem;
import com.hms.medicalrecord.repository.MedicalRecordRepository;
import com.hms.medicalrecord.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final DownstreamClient downstreamClient;

    public PrescriptionService(PrescriptionRepository prescriptionRepository,
                               MedicalRecordRepository medicalRecordRepository,
                               DownstreamClient downstreamClient) {
        this.prescriptionRepository = prescriptionRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.downstreamClient = downstreamClient;
    }

    @Transactional
    public Prescription createPrescription(PrescriptionRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.getPatientId() == null) errors.put("patientId", "patientId is required");
        if (req.getDoctorId() == null) errors.put("doctorId", "doctorId is required");
        if (req.getItems() == null || req.getItems().isEmpty()) {
            errors.put("items", "At least one medication item is required");
        }
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        Prescription rx = new Prescription();
        rx.setPrescriptionNumber("RX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        if (req.getMedicalRecordId() != null) {
            MedicalRecord record = medicalRecordRepository.findById(req.getMedicalRecordId())
                    .orElseThrow(() -> new ApiException(404, "Medical record not found with id: " + req.getMedicalRecordId()));
            rx.setMedicalRecord(record);
            if (req.getDiagnosisSummary() == null) rx.setDiagnosisSummary(record.getDiagnosis());
            if (req.getAppointmentId() == null) rx.setAppointmentId(record.getAppointmentId());
        } else {
            rx.setDiagnosisSummary(req.getDiagnosisSummary());
        }

        if (req.getAppointmentId() != null) rx.setAppointmentId(req.getAppointmentId());
        rx.setPatientId(req.getPatientId());
        rx.setPatientEmail(req.getPatientEmail());
        rx.setDoctorId(req.getDoctorId());
        rx.setDoctorName(req.getDoctorName());
        rx.setIssuedDate(req.getIssuedDate() != null ? req.getIssuedDate() : LocalDate.now());
        rx.setValidUntil(req.getValidUntil() != null ? req.getValidUntil() : rx.getIssuedDate().plusDays(30));
        if (req.getDiagnosisSummary() != null) rx.setDiagnosisSummary(req.getDiagnosisSummary());
        rx.setGeneralInstructions(req.getGeneralInstructions());
        rx.setStatus("ISSUED");

        List<PrescriptionItem> items = new ArrayList<>();
        for (PrescriptionRequest.ItemDto dto : req.getItems()) {
            if (isBlank(dto.getMedicationName()) || isBlank(dto.getDosage()) || isBlank(dto.getFrequency())) {
                throw new ApiException(400, "Each medication item requires medicationName, dosage, and frequency");
            }
            PrescriptionItem item = new PrescriptionItem();
            item.setPrescription(rx);
            item.setMedicationName(dto.getMedicationName().trim());
            item.setDosage(dto.getDosage().trim());
            item.setFrequency(dto.getFrequency().trim());
            item.setDurationDays(dto.getDurationDays() != null && dto.getDurationDays() > 0 ? dto.getDurationDays() : 5);
            item.setRoute(!isBlank(dto.getRoute()) ? dto.getRoute().trim().toUpperCase() : "ORAL");
            item.setQuantity(dto.getQuantity() != null && dto.getQuantity() > 0 ? dto.getQuantity() : 1);
            item.setInstructions(dto.getInstructions());
            items.add(item);
        }
        rx.setItems(items);

        Prescription saved = prescriptionRepository.save(rx);
        downstreamClient.notifyPrescriptionIssued(saved);
        return saved;
    }

    public Prescription getById(Long id) {
        return prescriptionRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Prescription not found with id: " + id));
    }

    public List<Prescription> getByPatient(Long patientId) {
        return prescriptionRepository.findByPatientIdOrderByIssuedDateDesc(patientId);
    }

    public List<Prescription> getByDoctor(Long doctorId) {
        return prescriptionRepository.findByDoctorIdOrderByIssuedDateDesc(doctorId);
    }

    public List<Prescription> getByAppointment(Long appointmentId) {
        return prescriptionRepository.findByAppointmentId(appointmentId);
    }

    public List<Prescription> getByMedicalRecord(Long recordId) {
        return prescriptionRepository.findByMedicalRecordId(recordId);
    }

    @Transactional
    public Prescription updateStatus(Long id, String status) {
        Prescription rx = getById(id);
        String next = status.trim().toUpperCase();
        if (!Set.of("ISSUED", "DISPENSED", "CANCELLED").contains(next)) {
            throw new ApiException(400, "Invalid status: " + next + ". Allowed: ISSUED, DISPENSED, CANCELLED");
        }
        rx.setStatus(next);
        return prescriptionRepository.save(rx);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
