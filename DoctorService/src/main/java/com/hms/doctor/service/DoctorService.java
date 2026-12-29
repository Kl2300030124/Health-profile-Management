package com.hms.doctor.service;

import com.hms.doctor.dto.AvailabilityRequest;
import com.hms.doctor.dto.AvailableDoctorResponse;
import com.hms.doctor.dto.DoctorRequest;
import com.hms.doctor.exception.ApiException;
import com.hms.doctor.model.Department;
import com.hms.doctor.model.Doctor;
import com.hms.doctor.model.DoctorAvailability;
import com.hms.doctor.repository.DepartmentRepository;
import com.hms.doctor.repository.DoctorAvailabilityRepository;
import com.hms.doctor.repository.DoctorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorAvailabilityRepository availabilityRepository;

    public DoctorService(DoctorRepository doctorRepository,
                         DepartmentRepository departmentRepository,
                         DoctorAvailabilityRepository availabilityRepository) {
        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
        this.availabilityRepository = availabilityRepository;
    }

    @Transactional
    public Doctor createDoctor(DoctorRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.getDepartmentId() == null) errors.put("departmentId", "Department ID is required");
        if (isBlank(req.getFirstName())) errors.put("firstName", "First name is required");
        if (isBlank(req.getLastName())) errors.put("lastName", "Last name is required");
        if (isBlank(req.getEmail()) || !req.getEmail().contains("@")) errors.put("email", "Valid email is required");
        if (isBlank(req.getSpecialization())) errors.put("specialization", "Specialization is required");
        if (isBlank(req.getLicenseNumber())) errors.put("licenseNumber", "License number is required");
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        if (doctorRepository.existsByEmailIgnoreCase(req.getEmail().trim())) {
            throw new ApiException(409, "Doctor already exists with email: " + req.getEmail());
        }
        if (doctorRepository.existsByLicenseNumberIgnoreCase(req.getLicenseNumber().trim())) {
            throw new ApiException(409, "Doctor already exists with license number: " + req.getLicenseNumber());
        }

        Department dept = departmentRepository.findById(req.getDepartmentId())
                .orElseThrow(() -> new ApiException(404, "Department not found with id: " + req.getDepartmentId()));

        Doctor doc = new Doctor();
        doc.setUserId(req.getUserId());
        doc.setDepartment(dept);
        doc.setFirstName(req.getFirstName().trim());
        doc.setLastName(req.getLastName().trim());
        doc.setEmail(req.getEmail().trim().toLowerCase());
        doc.setPhone(req.getPhone());
        doc.setSpecialization(req.getSpecialization().trim());
        doc.setQualification(req.getQualification());
        doc.setExperienceYears(req.getExperienceYears() != null ? req.getExperienceYears() : 0);
        doc.setConsultationFee(req.getConsultationFee() != null ? req.getConsultationFee() : new BigDecimal("500.00"));
        doc.setLicenseNumber(req.getLicenseNumber().trim());
        doc.setBio(req.getBio());
        doc.setStatus(!isBlank(req.getStatus()) ? req.getStatus().trim().toUpperCase() : "AVAILABLE");
        return doctorRepository.save(doc);
    }

    public List<Doctor> searchDoctors(Long departmentId, String specialization, String name, String status) {
        return doctorRepository.search(
                departmentId,
                emptyToNull(specialization),
                emptyToNull(name),
                emptyToNull(status != null ? status.toUpperCase() : null));
    }

    public Doctor getDoctorById(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Doctor not found with id: " + id));
    }

    @Transactional
    public Doctor updateDoctor(Long id, DoctorRequest req) {
        Doctor doc = getDoctorById(id);
        if (req.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(req.getDepartmentId())
                    .orElseThrow(() -> new ApiException(404, "Department not found with id: " + req.getDepartmentId()));
            doc.setDepartment(dept);
        }
        if (!isBlank(req.getFirstName())) doc.setFirstName(req.getFirstName().trim());
        if (!isBlank(req.getLastName())) doc.setLastName(req.getLastName().trim());
        if (req.getPhone() != null) doc.setPhone(req.getPhone());
        if (!isBlank(req.getSpecialization())) doc.setSpecialization(req.getSpecialization().trim());
        if (req.getQualification() != null) doc.setQualification(req.getQualification());
        if (req.getExperienceYears() != null) doc.setExperienceYears(req.getExperienceYears());
        if (req.getConsultationFee() != null) doc.setConsultationFee(req.getConsultationFee());
        if (req.getBio() != null) doc.setBio(req.getBio());
        if (!isBlank(req.getStatus())) doc.setStatus(req.getStatus().trim().toUpperCase());
        return doctorRepository.save(doc);
    }

    @Transactional
    public void deactivateDoctor(Long id) {
        Doctor doc = getDoctorById(id);
        doc.setStatus("UNAVAILABLE");
        doctorRepository.save(doc);
    }

    public List<AvailableDoctorResponse> findAvailableDoctors(Long departmentId, String specialization, LocalDate date) {
        List<Doctor> doctors = searchDoctors(departmentId, specialization, null, "AVAILABLE");
        List<AvailableDoctorResponse> result = new ArrayList<>();
        for (Doctor doc : doctors) {
            List<DoctorAvailability> openSlots;
            if (date != null) {
                openSlots = availabilityRepository.findByDoctorIdAndAvailableDateAndStatusOrderByStartTimeAsc(
                        doc.getId(), date, "OPEN");
            } else {
                openSlots = availabilityRepository.findByDoctorIdOrderByAvailableDateAscStartTimeAsc(doc.getId())
                        .stream()
                        .filter(s -> "OPEN".equals(s.getStatus()) && !s.getAvailableDate().isBefore(LocalDate.now()))
                        .toList();
            }
            if (!openSlots.isEmpty()) {
                result.add(new AvailableDoctorResponse(doc, openSlots));
            }
        }
        return result;
    }

    @Transactional
    public List<DoctorAvailability> createAvailabilitySlots(AvailabilityRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.getDoctorId() == null) errors.put("doctorId", "Doctor ID is required");
        if (req.getAvailableDate() == null) errors.put("availableDate", "Available date is required");
        if (req.getStartTime() == null) errors.put("startTime", "Start time is required");
        if (req.getEndTime() == null) errors.put("endTime", "End time is required");
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new ApiException(400, "endTime must be after startTime");
        }

        Doctor doctor = getDoctorById(req.getDoctorId());
        int duration = (req.getSlotDurationMinutes() != null && req.getSlotDurationMinutes() >= 10)
                ? req.getSlotDurationMinutes() : 30;

        List<DoctorAvailability> created = new ArrayList<>();
        LocalTime cursor = req.getStartTime();
        while (!cursor.plusMinutes(duration).isAfter(req.getEndTime())) {
            LocalTime slotEnd = cursor.plusMinutes(duration);
            Optional<DoctorAvailability> existing = availabilityRepository
                    .findByDoctorIdAndAvailableDateAndStartTime(doctor.getId(), req.getAvailableDate(), cursor);
            if (existing.isEmpty()) {
                DoctorAvailability slot = new DoctorAvailability();
                slot.setDoctor(doctor);
                slot.setAvailableDate(req.getAvailableDate());
                slot.setStartTime(cursor);
                slot.setEndTime(slotEnd);
                slot.setSlotDurationMinutes(duration);
                slot.setStatus("OPEN");
                slot.setNotes(req.getNotes());
                created.add(availabilityRepository.save(slot));
            }
            cursor = slotEnd;
        }
        if (created.isEmpty()) {
            boolean alreadyExists = availabilityRepository
                    .findByDoctorIdAndAvailableDateAndStartTime(doctor.getId(), req.getAvailableDate(), req.getStartTime())
                    .isPresent();
            if (alreadyExists) {
                return availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
                        doctor.getId(), req.getAvailableDate());
            }
            // Single exact slot fallback if window is smaller than duration
            DoctorAvailability slot = new DoctorAvailability();
            slot.setDoctor(doctor);
            slot.setAvailableDate(req.getAvailableDate());
            slot.setStartTime(req.getStartTime());
            slot.setEndTime(req.getEndTime());
            slot.setSlotDurationMinutes(duration);
            slot.setStatus("OPEN");
            slot.setNotes(req.getNotes());
            created.add(availabilityRepository.save(slot));
        }
        return created;
    }

    public List<DoctorAvailability> getAvailabilityForDoctor(Long doctorId, LocalDate date, String status) {
        getDoctorById(doctorId);
        if (date != null && !isBlank(status)) {
            return availabilityRepository.findByDoctorIdAndAvailableDateAndStatusOrderByStartTimeAsc(
                    doctorId, date, status.trim().toUpperCase());
        } else if (date != null) {
            return availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(doctorId, date);
        }
        List<DoctorAvailability> all = availabilityRepository.findByDoctorIdOrderByAvailableDateAscStartTimeAsc(doctorId);
        if (!isBlank(status)) {
            String st = status.trim().toUpperCase();
            return all.stream().filter(s -> st.equals(s.getStatus())).toList();
        }
        return all;
    }

    public DoctorAvailability getSlotById(Long slotId) {
        return availabilityRepository.findById(slotId)
                .orElseThrow(() -> new ApiException(404, "Availability slot not found with id: " + slotId));
    }

    @Transactional
    public DoctorAvailability bookSlot(Long slotId, Long appointmentId) {
        DoctorAvailability slot = getSlotById(slotId);
        if (!"OPEN".equals(slot.getStatus())) {
            throw new ApiException(409, "Availability slot is not open (current status: " + slot.getStatus() + ")");
        }
        slot.setStatus("BOOKED");
        slot.setAppointmentId(appointmentId);
        return availabilityRepository.save(slot);
    }

    @Transactional
    public DoctorAvailability releaseSlot(Long slotId) {
        DoctorAvailability slot = getSlotById(slotId);
        slot.setStatus("OPEN");
        slot.setAppointmentId(null);
        return availabilityRepository.save(slot);
    }

    @Transactional
    public DoctorAvailability updateSlotStatus(Long slotId, String status) {
        DoctorAvailability slot = getSlotById(slotId);
        slot.setStatus(status.trim().toUpperCase());
        if ("OPEN".equals(slot.getStatus())) {
            slot.setAppointmentId(null);
        }
        return availabilityRepository.save(slot);
    }

    @Transactional
    public void deleteSlot(Long slotId) {
        DoctorAvailability slot = getSlotById(slotId);
        if ("BOOKED".equals(slot.getStatus())) {
            throw new ApiException(409, "Cannot delete a booked availability slot");
        }
        availabilityRepository.delete(slot);
    }

    private String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
