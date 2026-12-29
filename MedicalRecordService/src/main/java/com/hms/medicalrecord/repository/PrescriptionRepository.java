package com.hms.medicalrecord.repository;

import com.hms.medicalrecord.model.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByPatientIdOrderByIssuedDateDesc(Long patientId);
    List<Prescription> findByDoctorIdOrderByIssuedDateDesc(Long doctorId);
    List<Prescription> findByAppointmentId(Long appointmentId);
    List<Prescription> findByMedicalRecordId(Long medicalRecordId);
}
