package com.hms.billing.repository;

import com.hms.billing.model.Bill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {
    List<Bill> findByPatientIdOrderByIssuedAtDesc(Long patientId);
    Optional<Bill> findByAppointmentId(Long appointmentId);
    List<Bill> findByStatusOrderByIssuedAtDesc(String status);
}
