package com.hms.patient.repository;

import com.hms.patient.model.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByUserId(Long userId);
    Optional<Patient> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);

    @Query("SELECT p FROM Patient p WHERE LOWER(p.firstName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.email) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.patientCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR (p.phone IS NOT NULL AND p.phone LIKE CONCAT('%', :q, '%'))")
    List<Patient> search(@Param("q") String query);
}
