package com.hms.appointment;

import com.hms.appointment.client.ServiceClient;
import com.hms.appointment.dto.BookAppointmentRequest;
import com.hms.appointment.model.Appointment;
import com.hms.appointment.repository.AppointmentRepository;
import com.hms.appointment.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppointmentServiceTest {

    private AppointmentRepository appointmentRepository;
    private ServiceClient serviceClient;
    private AppointmentService appointmentService;

    @BeforeEach
    void setUp() {
        appointmentRepository = Mockito.mock(AppointmentRepository.class);
        serviceClient = Mockito.mock(ServiceClient.class);
        appointmentService = new AppointmentService(appointmentRepository, serviceClient);
    }

    @Test
    void bookAppointmentReservesSlotAndNotifiesPatient() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        when(serviceClient.getPatient(1L)).thenReturn(Map.of(
                "id", 1L, "firstName", "Rohan", "lastName", "Verma", "email", "rohan@example.com"));
        when(serviceClient.getDoctor(2L)).thenReturn(Map.of(
                "id", 2L, "firstName", "Ananya", "lastName", "Rao",
                "consultationFee", new BigDecimal("800.00"),
                "department", Map.of("id", 10L, "name", "Cardiology")));
        when(serviceClient.getAvailabilitySlot(3L)).thenReturn(Map.of(
                "id", 3L, "status", "OPEN", "availableDate", tomorrow.toString(),
                "startTime", "09:00:00", "endTime", "09:30:00",
                "doctor", Map.of("id", 2L)));
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusNot(
                2L, tomorrow, LocalTime.of(9, 0), "CANCELLED")).thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId(77L);
            return a;
        });

        BookAppointmentRequest req = new BookAppointmentRequest();
        req.setPatientId(1L);
        req.setDoctorId(2L);
        req.setAvailabilitySlotId(3L);
        req.setReasonForVisit("Routine cardiac checkup");

        Appointment saved = appointmentService.bookAppointment(req);

        assertEquals(77L, saved.getId());
        assertEquals("BOOKED", saved.getStatus());
        assertEquals("Dr. Ananya Rao", saved.getDoctorName());
        assertEquals("Cardiology", saved.getDepartmentName());
        verify(serviceClient).bookSlot(3L, 77L);
        verify(serviceClient).sendNotification(eq(saved), eq("APPOINTMENT_BOOKED"), anyString(), anyString());
    }

    @Test
    void completingAppointmentTriggersBillingAndNotification() {
        Appointment appt = new Appointment();
        appt.setId(77L);
        appt.setAppointmentNumber("APT-12345678");
        appt.setPatientId(1L);
        appt.setDoctorId(2L);
        appt.setDoctorName("Dr. Ananya Rao");
        appt.setStatus("IN_CONSULTATION");
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(appt));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        Appointment updated = appointmentService.updateStatus(77L, "COMPLETED", "BP normal, Rx issued");

        assertEquals("COMPLETED", updated.getStatus());
        verify(serviceClient).createConsultationBill(updated);
        verify(serviceClient).sendNotification(eq(updated), eq("APPOINTMENT_COMPLETED"), anyString(), anyString());
    }
}
