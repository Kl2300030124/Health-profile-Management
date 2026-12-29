package com.hms.medicalrecord.client;

import com.hms.medicalrecord.model.MedicalRecord;
import com.hms.medicalrecord.model.Prescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

@Component
public class DownstreamClient {

    private static final Logger log = LoggerFactory.getLogger(DownstreamClient.class);

    private final RestClient restClient;
    private final String patientUrl;
    private final String notificationUrl;
    private final String internalServiceKey;

    public DownstreamClient(RestClient restClient,
                            @Value("${services.patient.url}") String patientUrl,
                            @Value("${services.notification.url}") String notificationUrl,
                            @Value("${app.internal.service-key}") String internalServiceKey) {
        this.restClient = restClient;
        this.patientUrl = patientUrl;
        this.notificationUrl = notificationUrl;
        this.internalServiceKey = internalServiceKey;
    }

    public void recordEmrHistory(MedicalRecord record) {
        postHistory(record.getPatientId(), "MEDICAL_RECORD_CREATED", record.getId(),
                "Medical Record Added (" + record.getRecordNumber() + ")",
                "Diagnosis: " + record.getDiagnosis(), "DOCTOR");
    }

    public void notifyPrescriptionIssued(Prescription rx) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("recipientPatientId", rx.getPatientId());
            body.put("recipientEmail", rx.getPatientEmail());
            body.put("recipientRole", "PATIENT");
            body.put("channel", "EMAIL");
            body.put("notificationType", "PRESCRIPTION_ISSUED");
            body.put("subject", "New Prescription Issued - " + rx.getPrescriptionNumber());
            body.put("message", "A new prescription (" + rx.getPrescriptionNumber() + ") with "
                    + rx.getItems().size() + " medication(s) has been issued"
                    + (rx.getDoctorName() != null ? " by " + rx.getDoctorName() : "") + ".");
            body.put("referenceId", rx.getId());

            restClient.post()
                    .uri(notificationUrl + "/api/notifications")
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not send prescription notification for {}: {}", rx.getPrescriptionNumber(), ex.getMessage());
        }

        postHistory(rx.getPatientId(), "PRESCRIPTION_ISSUED", rx.getId(),
                "Prescription Issued (" + rx.getPrescriptionNumber() + ")",
                rx.getDiagnosisSummary() != null ? rx.getDiagnosisSummary() : rx.getItems().size() + " medication(s) prescribed.",
                "DOCTOR");
    }

    private void postHistory(Long patientId, String eventType, Long refId, String title, String summary, String role) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("eventType", eventType);
            body.put("referenceId", refId);
            body.put("title", title);
            body.put("summary", summary);
            body.put("recordedByRole", role);

            restClient.post()
                    .uri(patientUrl + "/api/patients/{id}/history/events", patientId)
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not append patient history event {} for patientId={}: {}", eventType, patientId, ex.getMessage());
        }
    }
}
