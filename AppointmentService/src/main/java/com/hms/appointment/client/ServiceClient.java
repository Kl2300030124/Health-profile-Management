package com.hms.appointment.client;

import com.hms.appointment.model.Appointment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ServiceClient.class);

    private final RestClient restClient;
    private final String patientUrl;
    private final String doctorUrl;
    private final String billingUrl;
    private final String notificationUrl;
    private final String internalServiceKey;

    public ServiceClient(RestClient restClient,
                         @Value("${services.patient.url}") String patientUrl,
                         @Value("${services.doctor.url}") String doctorUrl,
                         @Value("${services.billing.url}") String billingUrl,
                         @Value("${services.notification.url}") String notificationUrl,
                         @Value("${app.internal.service-key}") String internalServiceKey) {
        this.restClient = restClient;
        this.patientUrl = patientUrl;
        this.doctorUrl = doctorUrl;
        this.billingUrl = billingUrl;
        this.notificationUrl = notificationUrl;
        this.internalServiceKey = internalServiceKey;
    }

    public Map<String, Object> getPatient(Long patientId) {
        return restClient.get()
                .uri(patientUrl + "/api/patients/{id}", patientId)
                .header("X-Service-Key", internalServiceKey)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    public Map<String, Object> getDoctor(Long doctorId) {
        return restClient.get()
                .uri(doctorUrl + "/api/doctors/{id}", doctorId)
                .header("X-Service-Key", internalServiceKey)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    public Map<String, Object> getAvailabilitySlot(Long slotId) {
        return restClient.get()
                .uri(doctorUrl + "/api/availability/{id}", slotId)
                .header("X-Service-Key", internalServiceKey)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    public void bookSlot(Long slotId, Long appointmentId) {
        restClient.post()
                .uri(doctorUrl + "/api/availability/{id}/book", slotId)
                .header("X-Service-Key", internalServiceKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("appointmentId", appointmentId))
                .retrieve()
                .toBodilessEntity();
    }

    public void releaseSlot(Long slotId) {
        try {
            restClient.post()
                    .uri(doctorUrl + "/api/availability/{id}/release", slotId)
                    .header("X-Service-Key", internalServiceKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not release slot {}: {}", slotId, ex.getMessage());
        }
    }

    public void createConsultationBill(Appointment appt) {
        try {
            Map<String, Object> item = new HashMap<>();
            item.put("description", "Consultation with " + appt.getDoctorName() + " (" + appt.getAppointmentNumber() + ")");
            item.put("category", "CONSULTATION");
            item.put("quantity", 1);
            item.put("unitPrice", appt.getConsultationFee() != null ? appt.getConsultationFee() : new BigDecimal("500.00"));

            Map<String, Object> billReq = new HashMap<>();
            billReq.put("patientId", appt.getPatientId());
            billReq.put("patientEmail", appt.getPatientEmail());
            billReq.put("appointmentId", appt.getId());
            billReq.put("doctorId", appt.getDoctorId());
            billReq.put("notes", "Auto-generated on consultation completion for appointment " + appt.getAppointmentNumber());
            billReq.put("items", List.of(item));

            restClient.post()
                    .uri(billingUrl + "/api/bills")
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(billReq)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not auto-generate bill for appointment {}: {}", appt.getId(), ex.getMessage());
        }
    }

    public void sendNotification(Appointment appt, String type, String subject, String message) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("recipientPatientId", appt.getPatientId());
            body.put("recipientEmail", appt.getPatientEmail());
            body.put("recipientRole", "PATIENT");
            body.put("channel", "EMAIL");
            body.put("notificationType", type);
            body.put("subject", subject);
            body.put("message", message);
            body.put("referenceId", appt.getId());

            restClient.post()
                    .uri(notificationUrl + "/api/notifications")
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not send {} notification for appointment {}: {}", type, appt.getId(), ex.getMessage());
        }
    }

    public void recordPatientHistory(Appointment appt, String eventType, String title, String summary, String role) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("eventType", eventType);
            body.put("referenceId", appt.getId());
            body.put("title", title);
            body.put("summary", summary);
            body.put("recordedByRole", role);

            restClient.post()
                    .uri(patientUrl + "/api/patients/{id}/history/events", appt.getPatientId())
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not append patient history for appointment {}: {}", appt.getId(), ex.getMessage());
        }
    }
}
