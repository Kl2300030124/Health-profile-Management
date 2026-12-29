package com.hms.billing.repository;

import com.hms.billing.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByBillIdOrderByPaidAtDesc(Long billId);
    List<Payment> findByPatientIdOrderByPaidAtDesc(Long patientId);
}
