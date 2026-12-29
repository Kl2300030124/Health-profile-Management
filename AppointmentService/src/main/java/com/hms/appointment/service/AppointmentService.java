package com.hms.appointment.service;

import com.hms.appointment.client.ServiceClient;
import com.hms.appointment.dto.BookAppointmentRequest;
import com.hms.appointment.dto.RescheduleRequest;
import com.hms.appointment.exception.ApiException;
import com.hms.appointment.model.Appointment;
import com.hms.appointment.repository.AppointmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final ServiceClient serviceClient;

    public AppointmentService(AppointmentRepository appointmentRepository, ServiceClient serviceClient) {
        this.appointmentRepository = appointmentRepository;
        this.serviceClient = serviceClient;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public Appointment bookAppointment(BookAppointmentRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.getPatientId() == null) errors.put("patientId", "patientId is required");
        if (req.getDoctorId() == null) errors.put("doctorId", "doctorId is required");
        if (req.getAvailabilitySlotId() == null && (req.getAppointmentDate() == null || req.getStartTime() == null)) {
            errors.put("availabilitySlotId", "Provide availabilitySlotId or both appointmentDate and startTime");
        }
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        Map<String, Object> patient = fetchOrThrow(() -> serviceClient.getPatient(req.getPatientId()),
                "Patient not found with id: " + req.getPatientId());
        Map<String, Object> doctor = fetchOrThrow(() -> serviceClient.getDoctor(req.getDoctorId()),
                "Doctor not found with id: " + req.getDoctorId());

        LocalDate apptDate = req.getAppointmentDate();
        LocalTime startTime = req.getStartTime();
        LocalTime endTime = req.getEndTime();
        Long slotId = req.getAvailabilitySlotId();

        if (slotId != null) {
            Map<String, Object> slot = fetchOrThrow(() -> serviceClient.getAvailabilitySlot(slotId),
                    "Availability slot not found with id: " + slotId);
            String slotStatus = String.valueOf(slot.get("status"));
            if (!"OPEN".equalsIgnoreCase(slotStatus)) {
                throw new ApiException(409, "Selected slot is not available (status: " + slotStatus + ")");
            }
            Object slotDoctor = slot.get("doctor");
            if (slotDoctor instanceof Map<?, ?> docMap && docMap.get("id") instanceof Number num
                    && num.longValue() != req.getDoctorId()) {
                throw new ApiException(400, "Selected slot does not belong to doctorId: " + req.getDoctorId());
            }
            apptDate = LocalDate.parse(String.valueOf(slot.get("availableDate")));
            startTime = LocalTime.parse(String.valueOf(slot.get("startTime")));
            endTime = LocalTime.parse(String.valueOf(slot.get("endTime")));
        } else if (endTime == null) {
            endTime = startTime.plusMinutes(30);
        }

        if (appointmentRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusNot(
                req.getDoctorId(), apptDate, startTime, "CANCELLED")) {
            throw new ApiException(409, "Doctor already has an appointment booked for " + apptDate + " at " + startTime);
        }

        Appointment appt = new Appointment();
        appt.setAppointmentNumber("APT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        appt.setPatientId(req.getPatientId());
        appt.setPatientName((str(patient.get("firstName")) + " " + str(patient.get("lastName"))).trim());
        appt.setPatientEmail(str(patient.get("email")));
        appt.setDoctorId(req.getDoctorId());
        appt.setDoctorName("Dr. " + (str(doctor.get("firstName")) + " " + str(doctor.get("lastName"))).trim());

        if (doctor.get("department") instanceof Map<?, ?> deptMap) {
            if (deptMap.get("id") instanceof Number num) appt.setDepartmentId(num.longValue());
            appt.setDepartmentName(str(deptMap.get("name")));
        }
        Object feeObj = doctor.get("consultationFee");
        appt.setConsultationFee(feeObj != null ? new BigDecimal(String.valueOf(feeObj)) : new BigDecimal("500.00"));

        appt.setAvailabilitySlotId(slotId);
        appt.setAppointmentDate(apptDate);
        appt.setStartTime(startTime);
        appt.setEndTime(endTime);
        appt.setReasonForVisit(req.getReasonForVisit());
        appt.setSymptoms(req.getSymptoms());
        appt.setStatus("BOOKED");

        Appointment saved = appointmentRepository.save(appt);

        if (slotId != null) {
            try {
                serviceClient.bookSlot(slotId, saved.getId());
            } catch (HttpClientErrorException ex) {
                throw new ApiException(ex.getStatusCode().value(), "Failed to reserve slot in DoctorService: " + ex.getResponseBodyAsString());
            }
        }

        serviceClient.sendNotification(saved, "APPOINTMENT_BOOKED",
                "Appointment Confirmed - " + saved.getAppointmentNumber(),
                "Your appointment with " + saved.getDoctorName() + " (" + saved.getDepartmentName()
                        + ") is booked for " + saved.getAppointmentDate() + " at " + saved.getStartTime() + ".");
        serviceClient.recordPatientHistory(saved, "APPOINTMENT_BOOKED",
                "Appointment Booked: " + saved.getDoctorName(),
                "Scheduled for " + saved.getAppointmentDate() + " " + saved.getStartTime() + " (" + saved.getAppointmentNumber() + ").",
                "PATIENT");

        return saved;
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Appointment not found with id: " + id));
    }

    public List<Appointment> getAll(Long patientId, Long doctorId, LocalDate date, String status) {
        if (patientId != null) return appointmentRepository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(patientId);
        if (doctorId != null && date != null) return appointmentRepository.findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(doctorId, date);
        if (doctorId != null) return appointmentRepository.findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(doctorId);
        if (date != null) return appointmentRepository.findByAppointmentDateOrderByStartTimeAsc(date);
        if (status != null && !status.isBlank()) return appointmentRepository.findByStatusOrderByAppointmentDateDesc(status.toUpperCase());
        return appointmentRepository.findAll();
    }

    public List<Appointment> getByPatient(Long patientId) {
        return appointmentRepository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(patientId);
    }

    public List<Appointment> getByDoctor(Long doctorId) {
        return appointmentRepository.findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(doctorId);
    }

    @Transactional
    public Appointment reschedule(Long id, RescheduleRequest req) {
        Appointment appt = getById(id);
        if ("CANCELLED".equals(appt.getStatus()) || "COMPLETED".equals(appt.getStatus())) {
            throw new ApiException(409, "Cannot reschedule appointment in status: " + appt.getStatus());
        }

        Long oldSlotId = appt.getAvailabilitySlotId();
        LocalDate newDate = req.getNewDate();
        LocalTime newStart = req.getNewStartTime();
        LocalTime newEnd = req.getNewEndTime();

        if (req.getNewAvailabilitySlotId() != null) {
            Map<String, Object> slot = fetchOrThrow(() -> serviceClient.getAvailabilitySlot(req.getNewAvailabilitySlotId()),
                    "New availability slot not found with id: " + req.getNewAvailabilitySlotId());
            if (!"OPEN".equalsIgnoreCase(String.valueOf(slot.get("status")))) {
                throw new ApiException(409, "New slot is not OPEN");
            }
            newDate = LocalDate.parse(String.valueOf(slot.get("availableDate")));
            newStart = LocalTime.parse(String.valueOf(slot.get("startTime")));
            newEnd = LocalTime.parse(String.valueOf(slot.get("endTime")));
            serviceClient.bookSlot(req.getNewAvailabilitySlotId(), appt.getId());
            appt.setAvailabilitySlotId(req.getNewAvailabilitySlotId());
        } else if (newDate == null || newStart == null) {
            throw new ApiException(400, "Provide newAvailabilitySlotId or both newDate and newStartTime");
        } else if (newEnd == null) {
            newEnd = newStart.plusMinutes(30);
        }

        if (oldSlotId != null && !oldSlotId.equals(req.getNewAvailabilitySlotId())) {
            serviceClient.releaseSlot(oldSlotId);
        }

        appt.setAppointmentDate(newDate);
        appt.setStartTime(newStart);
        appt.setEndTime(newEnd);
        appt.setStatus("RESCHEDULED");
        Appointment saved = appointmentRepository.save(appt);

        serviceClient.sendNotification(saved, "APPOINTMENT_RESCHEDULED",
                "Appointment Rescheduled - " + saved.getAppointmentNumber(),
                "Your appointment with " + saved.getDoctorName() + " has been moved to "
                        + saved.getAppointmentDate() + " at " + saved.getStartTime() + ".");
        serviceClient.recordPatientHistory(saved, "APPOINTMENT_RESCHEDULED",
                "Appointment Rescheduled: " + saved.getAppointmentNumber(),
                "Moved to " + saved.getAppointmentDate() + " " + saved.getStartTime() + ".",
                "SYSTEM");
        return saved;
    }

    @Transactional
    public Appointment cancel(Long id, String reason) {
        Appointment appt = getById(id);
        if ("COMPLETED".equals(appt.getStatus()) || "CANCELLED".equals(appt.getStatus())) {
            throw new ApiException(409, "Cannot cancel appointment in status: " + appt.getStatus());
        }
        appt.setStatus("CANCELLED");
        appt.setCancellationReason(reason);
        Appointment saved = appointmentRepository.save(appt);

        if (saved.getAvailabilitySlotId() != null) {
            serviceClient.releaseSlot(saved.getAvailabilitySlotId());
        }

        serviceClient.sendNotification(saved, "APPOINTMENT_CANCELLED",
                "Appointment Cancelled - " + saved.getAppointmentNumber(),
                "Your appointment with " + saved.getDoctorName() + " on " + saved.getAppointmentDate()
                        + " has been cancelled." + (reason != null ? " Reason: " + reason : ""));
        serviceClient.recordPatientHistory(saved, "APPOINTMENT_CANCELLED",
                "Appointment Cancelled: " + saved.getAppointmentNumber(),
                reason != null ? reason : "Cancelled.", "PATIENT");
        return saved;
    }

    @Transactional
    public Appointment updateStatus(Long id, String status, String consultationNotes) {
        Appointment appt = getById(id);
        String next = status.trim().toUpperCase();
        Set<String> allowed = Set.of("BOOKED", "CONFIRMED", "IN_CONSULTATION", "COMPLETED", "NO_SHOW");
        if (!allowed.contains(next)) {
            throw new ApiException(400, "Invalid status: " + next + ". Use /cancel endpoint to cancel.");
        }
        appt.setStatus(next);
        if (consultationNotes != null && !consultationNotes.isBlank()) {
            appt.setConsultationNotes(consultationNotes);
        }
        Appointment saved = appointmentRepository.save(appt);

        if ("COMPLETED".equals(next)) {
            serviceClient.createConsultationBill(saved);
            serviceClient.sendNotification(saved, "APPOINTMENT_COMPLETED",
                    "Consultation Completed - " + saved.getAppointmentNumber(),
                    "Your consultation with " + saved.getDoctorName() + " is complete. Invoice and any prescribed medications are now available.");
            serviceClient.recordPatientHistory(saved, "CONSULTATION_COMPLETED",
                    "Consultation Completed: " + saved.getDoctorName(),
                    consultationNotes != null ? consultationNotes : "Consultation completed.", "DOCTOR");
        }
        return saved;
    }

    private Map<String, Object> fetchOrThrow(java.util.function.Supplier<Map<String, Object>> call, String notFoundMsg) {
        try {
            Map<String, Object> res = call.get();
            if (res == null) throw new ApiException(404, notFoundMsg);
            return res;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ApiException(404, notFoundMsg);
        } catch (HttpClientErrorException ex) {
            throw new ApiException(ex.getStatusCode().value(), ex.getResponseBodyAsString());
        }
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
