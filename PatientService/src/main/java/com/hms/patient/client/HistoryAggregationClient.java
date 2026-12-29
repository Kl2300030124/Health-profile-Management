package com.hms.patient.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class HistoryAggregationClient {

    private static final Logger log = LoggerFactory.getLogger(HistoryAggregationClient.class);

    private final RestClient restClient;
    private final String appointmentUrl;
    private final String medicalRecordUrl;
    private final String billingUrl;
    private final String internalServiceKey;

    public HistoryAggregationClient(
            RestClient restClient,
            @Value("${services.appointment.url}") String appointmentUrl,
            @Value("${services.medical-record.url}") String medicalRecordUrl,
            @Value("${services.billing.url}") String billingUrl,
            @Value("${app.internal.service-key}") String internalServiceKey) {
        this.restClient = restClient;
        this.appointmentUrl = appointmentUrl;
        this.medicalRecordUrl = medicalRecordUrl;
        this.billingUrl = billingUrl;
        this.internalServiceKey = internalServiceKey;
    }

    public List<Map<String, Object>> fetchAppointments(Long patientId) {
        return fetchList(appointmentUrl + "/api/appointments/patient/" + patientId, "appointments");
    }

    public List<Map<String, Object>> fetchMedicalRecords(Long patientId) {
        return fetchList(medicalRecordUrl + "/api/medical-records/patient/" + patientId, "medical records");
    }

    public List<Map<String, Object>> fetchPrescriptions(Long patientId) {
        return fetchList(medicalRecordUrl + "/api/prescriptions/patient/" + patientId, "prescriptions");
    }

    public List<Map<String, Object>> fetchBills(Long patientId) {
        return fetchList(billingUrl + "/api/bills/patient/" + patientId, "bills");
    }

    private List<Map<String, Object>> fetchList(String url, String label) {
        try {
            List<Map<String, Object>> res = restClient.get()
                    .uri(url)
                    .header("X-Service-Key", internalServiceKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
            return res != null ? res : Collections.emptyList();
        } catch (Exception ex) {
            log.warn("Could not fetch {} from {}: {}", label, url, ex.getMessage());
            return Collections.emptyList();
        }
    }
}
