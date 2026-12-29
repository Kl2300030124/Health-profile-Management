package com.hms.doctor.repository;

import com.hms.doctor.model.DoctorAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, Long> {
    List<DoctorAvailability> findByDoctorIdOrderByAvailableDateAscStartTimeAsc(Long doctorId);
    List<DoctorAvailability> findByDoctorIdAndAvailableDateOrderByStartTimeAsc(Long doctorId, LocalDate date);
    List<DoctorAvailability> findByDoctorIdAndAvailableDateAndStatusOrderByStartTimeAsc(Long doctorId, LocalDate date, String status);
    List<DoctorAvailability> findByAvailableDateAndStatusOrderByStartTimeAsc(LocalDate date, String status);
    List<DoctorAvailability> findByStatusOrderByAvailableDateAscStartTimeAsc(String status);
    Optional<DoctorAvailability> findByDoctorIdAndAvailableDateAndStartTime(Long doctorId, LocalDate date, LocalTime startTime);
}
