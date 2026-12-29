package com.hms.patient.dto;

import com.hms.patient.model.Patient;
import com.hms.patient.model.PatientHistoryEvent;

import java.util.List;
import java.util.Map;

public class PatientHistoryResponse {
    private Patient patient;
    private List<PatientHistoryEvent> timelineEvents;
    private List<Map<String, Object>> appointments;
    private List<Map<String, Object>> medicalRecords;
    private List<Map<String, Object>> prescriptions;
    private List<Map<String, Object>> bills;

    public PatientHistoryResponse(Patient patient,
                                  List<PatientHistoryEvent> timelineEvents,
                                  List<Map<String, Object>> appointments,
                                  List<Map<String, Object>> medicalRecords,
                                  List<Map<String, Object>> prescriptions,
                                  List<Map<String, Object>> bills) {
        this.patient = patient;
        this.timelineEvents = timelineEvents;
        this.appointments = appointments;
        this.medicalRecords = medicalRecords;
        this.prescriptions = prescriptions;
        this.bills = bills;
    }

    public Patient getPatient() { return patient; }
    public List<PatientHistoryEvent> getTimelineEvents() { return timelineEvents; }
    public List<Map<String, Object>> getAppointments() { return appointments; }
    public List<Map<String, Object>> getMedicalRecords() { return medicalRecords; }
    public List<Map<String, Object>> getPrescriptions() { return prescriptions; }
    public List<Map<String, Object>> getBills() { return bills; }
}
