package com.hms.auth.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

@Component
public class DownstreamClient {

    private static final Logger log = LoggerFactory.getLogger(DownstreamClient.class);

    private final RestClient restClient;
    private final String patientServiceUrl;
    private final String notificationServiceUrl;
    private final String internalServiceKey;

    public DownstreamClient(
            RestClient restClient,
            @Value("${services.patient.url}") String patientServiceUrl,
            @Value("${services.notification.url}") String notificationServiceUrl,
            @Value("${app.internal.service-key}") String internalServiceKey) {
        this.restClient = restClient;
        this.patientServiceUrl = patientServiceUrl;
        this.notificationServiceUrl = notificationServiceUrl;
        this.internalServiceKey = internalServiceKey;
    }

    public Long createPatientProfile(Map<String, Object> payload) {
        try {
            Map<String, Object> response = restClient.post()
                    .uri(patientServiceUrl + "/api/patients")
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (response != null && response.get("id") instanceof Number num) {
                return num.longValue();
            }
        } catch (Exception ex) {
            log.warn("Could not auto-create patient profile in PatientService: {}", ex.getMessage());
        }
        return null;
    }

    public Long lookupPatientIdByUserId(Long userId) {
        try {
            Map<String, Object> response = restClient.get()
                    .uri(patientServiceUrl + "/api/patients/by-user/{userId}", userId)
                    .header("X-Service-Key", internalServiceKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (response != null && response.get("id") instanceof Number num) {
                return num.longValue();
            }
        } catch (Exception ex) {
            log.debug("Patient profile lookup skipped for userId={}: {}", userId, ex.getMessage());
        }
        return null;
    }

    public void sendWelcomeNotification(Long userId, Long patientId, String email, String phone, String role, String fullName) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("recipientUserId", userId);
            body.put("recipientPatientId", patientId);
            body.put("recipientEmail", email);
            body.put("recipientPhone", phone);
            body.put("recipientRole", role);
            body.put("channel", "EMAIL");
            body.put("notificationType", "REGISTRATION");
            body.put("subject", "Welcome to Hospital Management System");
            body.put("message", "Hello " + fullName + ", your " + role + " account has been successfully registered.");
            body.put("referenceId", userId);

            restClient.post()
                    .uri(notificationServiceUrl + "/api/notifications")
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not send welcome notification via NotificationService: {}", ex.getMessage());
        }
    }
}
