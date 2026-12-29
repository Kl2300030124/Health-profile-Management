package com.hms.billing.controller;

import com.hms.billing.dto.CreateBillRequest;
import com.hms.billing.dto.PaymentRequest;
import com.hms.billing.model.Bill;
import com.hms.billing.model.Payment;
import com.hms.billing.service.BillingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bills")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @PostMapping
    public ResponseEntity<Bill> createBill(@RequestBody CreateBillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.createBill(request));
    }

    @GetMapping
    public ResponseEntity<List<Bill>> listBills(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(billingService.getAllBills(status));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary() {
        return ResponseEntity.ok(billingService.getRevenueSummary());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Bill> getBill(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.getBillById(id));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<Bill>> getByPatient(@PathVariable Long patientId) {
        return ResponseEntity.ok(billingService.getBillsByPatient(patientId));
    }

    @GetMapping("/appointment/{appointmentId}")
    public ResponseEntity<Bill> getByAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(billingService.getBillByAppointment(appointmentId));
    }

    @PostMapping("/{id}/payments")
    public ResponseEntity<Bill> pay(@PathVariable Long id, @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(billingService.processPayment(id, request));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<List<Payment>> getPayments(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.getPaymentsByBill(id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Bill> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.cancelBill(id));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<Bill> refund(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String notes = body != null ? body.get("notes") : null;
        return ResponseEntity.ok(billingService.refundBill(id, notes));
    }
}
