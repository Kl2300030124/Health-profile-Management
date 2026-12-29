package com.hms.billing.client;

import com.hms.billing.model.Bill;
import com.hms.billing.model.Payment;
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

    public void notifyInvoiceGenerated(Bill bill) {
        sendNotification(bill.getPatientId(), bill.getPatientEmail(), "INVOICE_GENERATED",
                "Invoice Generated - " + bill.getInvoiceNumber(),
                "Invoice " + bill.getInvoiceNumber() + " for amount " + bill.getTotalAmount()
                        + " has been issued. Balance due: " + bill.getBalanceDue() + ".", bill.getId());
        postHistory(bill.getPatientId(), "INVOICE_GENERATED", bill.getId(),
                "Invoice Generated (" + bill.getInvoiceNumber() + ")",
                "Total amount: " + bill.getTotalAmount() + ", Status: " + bill.getStatus());
    }

    public void notifyPaymentReceived(Bill bill, Payment payment) {
        sendNotification(bill.getPatientId(), bill.getPatientEmail(), "PAYMENT_RECEIVED",
                "Payment Received - " + payment.getPaymentReference(),
                "Payment of " + payment.getAmount() + " via " + payment.getPaymentMethod()
                        + " received for invoice " + bill.getInvoiceNumber()
                        + ". Remaining balance: " + bill.getBalanceDue() + ".", payment.getId());
        postHistory(bill.getPatientId(), "PAYMENT_RECEIVED", payment.getId(),
                "Payment Received (" + payment.getPaymentReference() + ")",
                "Amount: " + payment.getAmount() + " via " + payment.getPaymentMethod()
                        + " for " + bill.getInvoiceNumber() + ".");
    }

    private void sendNotification(Long patientId, String email, String type, String subject, String message, Long refId) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("recipientPatientId", patientId);
            body.put("recipientEmail", email);
            body.put("recipientRole", "PATIENT");
            body.put("channel", "EMAIL");
            body.put("notificationType", type);
            body.put("subject", subject);
            body.put("message", message);
            body.put("referenceId", refId);

            restClient.post()
                    .uri(notificationUrl + "/api/notifications")
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not send {} notification: {}", type, ex.getMessage());
        }
    }

    private void postHistory(Long patientId, String eventType, Long refId, String title, String summary) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("eventType", eventType);
            body.put("referenceId", refId);
            body.put("title", title);
            body.put("summary", summary);
            body.put("recordedByRole", "SYSTEM");

            restClient.post()
                    .uri(patientUrl + "/api/patients/{id}/history/events", patientId)
                    .header("X-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not append billing history for patientId={}: {}", patientId, ex.getMessage());
        }
    }
}
