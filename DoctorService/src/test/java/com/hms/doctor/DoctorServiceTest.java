package com.hms.doctor;

import com.hms.doctor.dto.AvailabilityRequest;
import com.hms.doctor.exception.ApiException;
import com.hms.doctor.model.Department;
import com.hms.doctor.model.Doctor;
import com.hms.doctor.model.DoctorAvailability;
import com.hms.doctor.repository.DepartmentRepository;
import com.hms.doctor.repository.DoctorAvailabilityRepository;
import com.hms.doctor.repository.DoctorRepository;
import com.hms.doctor.service.DoctorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DoctorServiceTest {

    private DoctorRepository doctorRepository;
    private DepartmentRepository departmentRepository;
    private DoctorAvailabilityRepository availabilityRepository;
    private DoctorService doctorService;

    @BeforeEach
    void setUp() {
        doctorRepository = Mockito.mock(DoctorRepository.class);
        departmentRepository = Mockito.mock(DepartmentRepository.class);
        availabilityRepository = Mockito.mock(DoctorAvailabilityRepository.class);
        doctorService = new DoctorService(doctorRepository, departmentRepository, availabilityRepository);
    }

    @Test
    void createAvailabilitySplitsWindowIntoThirtyMinuteSlots() {
        Doctor doc = new Doctor();
        doc.setId(10L);
        doc.setDepartment(new Department());
        when(doctorRepository.findById(10L)).thenReturn(Optional.of(doc));
        when(availabilityRepository.findByDoctorIdAndAvailableDateAndStartTime(any(), any(), any())).thenReturn(Optional.empty());
        when(availabilityRepository.save(any(DoctorAvailability.class))).thenAnswer(inv -> inv.getArgument(0));

        AvailabilityRequest req = new AvailabilityRequest();
        req.setDoctorId(10L);
        req.setAvailableDate(LocalDate.now().plusDays(2));
        req.setStartTime(LocalTime.of(9, 0));
        req.setEndTime(LocalTime.of(10, 30));
        req.setSlotDurationMinutes(30);

        List<DoctorAvailability> slots = doctorService.createAvailabilitySlots(req);

        assertEquals(3, slots.size());
        assertEquals(LocalTime.of(9, 0), slots.get(0).getStartTime());
        assertEquals(LocalTime.of(10, 30), slots.get(2).getEndTime());
    }

    @Test
    void bookSlotRejectsAlreadyBookedSlot() {
        DoctorAvailability slot = new DoctorAvailability();
        slot.setId(5L);
        slot.setStatus("BOOKED");
        when(availabilityRepository.findById(5L)).thenReturn(Optional.of(slot));

        ApiException ex = assertThrows(ApiException.class, () -> doctorService.bookSlot(5L, 99L));
        assertEquals(409, ex.getStatus());
    }
}
