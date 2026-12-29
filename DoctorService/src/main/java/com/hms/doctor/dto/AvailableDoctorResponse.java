package com.hms.doctor.dto;

import com.hms.doctor.model.Doctor;
import com.hms.doctor.model.DoctorAvailability;

import java.util.List;

public class AvailableDoctorResponse {
    private Doctor doctor;
    private List<DoctorAvailability> openSlots;

    public AvailableDoctorResponse(Doctor doctor, List<DoctorAvailability> openSlots) {
        this.doctor = doctor;
        this.openSlots = openSlots;
    }

    public Doctor getDoctor() { return doctor; }
    public List<DoctorAvailability> getOpenSlots() { return openSlots; }
}
