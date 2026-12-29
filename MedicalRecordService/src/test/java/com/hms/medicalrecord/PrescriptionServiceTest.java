package com.hms.medicalrecord;

import com.hms.medicalrecord.client.DownstreamClient;
import com.hms.medicalrecord.dto.PrescriptionRequest;
import com.hms.medicalrecord.model.MedicalRecord;
import com.hms.medicalrecord.model.Prescription;
import com.hms.medicalrecord.repository.MedicalRecordRepository;
import com.hms.medicalrecord.repository.PrescriptionRepository;
import com.hms.medicalrecord.service.PrescriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PrescriptionServiceTest {

    private PrescriptionRepository prescriptionRepository;
    private MedicalRecordRepository recordRepository;
    private DownstreamClient downstreamClient;
    private PrescriptionService prescriptionService;

    @BeforeEach
    void setUp() {
        prescriptionRepository = Mockito.mock(PrescriptionRepository.class);
        recordRepository = Mockito.mock(MedicalRecordRepository.class);
        downstreamClient = Mockito.mock(DownstreamClient.class);
        prescriptionService = new PrescriptionService(prescriptionRepository, recordRepository, downstreamClient);
    }

    @Test
    void createPrescriptionLinksRecordAndNotifiesPatient() {
        MedicalRecord record = new MedicalRecord();
        record.setId(5L);
        record.setAppointmentId(77L);
        record.setDiagnosis("Mild Hypertension");
        when(recordRepository.findById(5L)).thenReturn(Optional.of(record));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> {
            Prescription p = inv.getArgument(0);
            p.setId(9L);
            return p;
        });

        PrescriptionRequest.ItemDto item = new PrescriptionRequest.ItemDto();
        item.setMedicationName("Amlodipine");
        item.setDosage("5mg");
        item.setFrequency("Once daily");
        item.setDurationDays(30);

        PrescriptionRequest req = new PrescriptionRequest();
        req.setMedicalRecordId(5L);
        req.setPatientId(1L);
        req.setPatientEmail("rohan@example.com");
        req.setDoctorId(2L);
        req.setDoctorName("Dr. Ananya Rao");
        req.setItems(List.of(item));

        Prescription saved = prescriptionService.createPrescription(req);

        assertEquals(9L, saved.getId());
        assertEquals("ISSUED", saved.getStatus());
        assertEquals(1, saved.getItems().size());
        assertEquals("Mild Hypertension", saved.getDiagnosisSummary());
        verify(downstreamClient).notifyPrescriptionIssued(saved);
    }
}
