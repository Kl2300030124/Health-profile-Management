package com.hms.patient;

import com.hms.patient.client.HistoryAggregationClient;
import com.hms.patient.dto.PatientHistoryResponse;
import com.hms.patient.dto.PatientRequest;
import com.hms.patient.model.Patient;
import com.hms.patient.model.PatientHistoryEvent;
import com.hms.patient.repository.PatientHistoryEventRepository;
import com.hms.patient.repository.PatientRepository;
import com.hms.patient.service.PatientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PatientServiceTest {

    private PatientRepository patientRepository;
    private PatientHistoryEventRepository historyRepository;
    private HistoryAggregationClient historyClient;
    private PatientService patientService;

    @BeforeEach
    void setUp() {
        patientRepository = Mockito.mock(PatientRepository.class);
        historyRepository = Mockito.mock(PatientHistoryEventRepository.class);
        historyClient = Mockito.mock(HistoryAggregationClient.class);
        patientService = new PatientService(patientRepository, historyRepository, historyClient);
    }

    @Test
    void createPatientGeneratesCodeAndLogsHistoryEvent() {
        PatientRequest req = new PatientRequest();
        req.setUserId(101L);
        req.setFirstName("Rohan");
        req.setLastName("Verma");
        req.setEmail("rohan@example.com");

        when(patientRepository.existsByEmailIgnoreCase("rohan@example.com")).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(501L);
            return p;
        });

        Patient saved = patientService.createPatient(req);

        assertEquals(501L, saved.getId());
        assertTrue(saved.getPatientCode().startsWith("PAT-"));
        verify(historyRepository).save(any(PatientHistoryEvent.class));
    }

    @Test
    void fullHistoryAggregatesAllMicroservices() {
        Patient p = new Patient();
        p.setId(501L);
        p.setEmail("rohan@example.com");
        when(patientRepository.findById(501L)).thenReturn(Optional.of(p));
        when(historyRepository.findByPatientIdOrderByEventTimestampDesc(501L)).thenReturn(List.of());
        when(historyClient.fetchAppointments(501L)).thenReturn(List.of(Map.of("id", 1L)));
        when(historyClient.fetchMedicalRecords(501L)).thenReturn(List.of(Map.of("id", 2L)));
        when(historyClient.fetchPrescriptions(501L)).thenReturn(List.of(Map.of("id", 3L)));
        when(historyClient.fetchBills(501L)).thenReturn(List.of(Map.of("id", 4L)));

        PatientHistoryResponse res = patientService.getFullPatientHistory(501L);

        assertEquals(1, res.getAppointments().size());
        assertEquals(1, res.getMedicalRecords().size());
        assertEquals(1, res.getPrescriptions().size());
        assertEquals(1, res.getBills().size());
    }
}
