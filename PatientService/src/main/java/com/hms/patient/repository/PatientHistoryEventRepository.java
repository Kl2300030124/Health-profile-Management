package com.hms.patient.repository;

import com.hms.patient.model.PatientHistoryEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PatientHistoryEventRepository extends JpaRepository<PatientHistoryEvent, Long> {
    List<PatientHistoryEvent> findByPatientIdOrderByEventTimestampDesc(Long patientId);
}
