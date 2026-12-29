package com.hms.billing.service;

import com.hms.billing.client.DownstreamClient;
import com.hms.billing.dto.CreateBillRequest;
import com.hms.billing.dto.PaymentRequest;
import com.hms.billing.exception.ApiException;
import com.hms.billing.model.Bill;
import com.hms.billing.model.BillItem;
import com.hms.billing.model.Payment;
import com.hms.billing.repository.BillRepository;
import com.hms.billing.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BillingService {

    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final DownstreamClient downstreamClient;

    public BillingService(BillRepository billRepository,
                          PaymentRepository paymentRepository,
                          DownstreamClient downstreamClient) {
        this.billRepository = billRepository;
        this.paymentRepository = paymentRepository;
        this.downstreamClient = downstreamClient;
    }

    @Transactional
    public Bill createBill(CreateBillRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.getPatientId() == null) errors.put("patientId", "patientId is required");
        if (req.getItems() == null || req.getItems().isEmpty()) {
            errors.put("items", "At least one bill item is required");
        }
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        Bill bill = new Bill();
        bill.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        bill.setPatientId(req.getPatientId());
        bill.setPatientEmail(req.getPatientEmail());
        bill.setAppointmentId(req.getAppointmentId());
        bill.setDoctorId(req.getDoctorId());
        bill.setIssuedAt(LocalDateTime.now());
        bill.setDueDate(req.getDueDate() != null ? req.getDueDate() : LocalDate.now().plusDays(15));
        bill.setNotes(req.getNotes());

        BigDecimal subtotal = BigDecimal.ZERO;
        List<BillItem> items = new ArrayList<>();
        for (CreateBillRequest.ItemDto dto : req.getItems()) {
            if (dto.getDescription() == null || dto.getDescription().isBlank() || dto.getUnitPrice() == null) {
                throw new ApiException(400, "Each bill item requires description and unitPrice");
            }
            int qty = (dto.getQuantity() != null && dto.getQuantity() > 0) ? dto.getQuantity() : 1;
            BigDecimal lineTotal = dto.getUnitPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);

            BillItem item = new BillItem();
            item.setBill(bill);
            item.setDescription(dto.getDescription().trim());
            item.setCategory(dto.getCategory() != null ? dto.getCategory().trim().toUpperCase() : "CONSULTATION");
            item.setQuantity(qty);
            item.setUnitPrice(dto.getUnitPrice().setScale(2, RoundingMode.HALF_UP));
            item.setLineTotal(lineTotal);
            items.add(item);
        }

        BigDecimal tax = req.getTaxAmount() != null ? req.getTaxAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal discount = req.getDiscountAmount() != null ? req.getDiscountAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal total = subtotal.add(tax).subtract(discount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        bill.setItems(items);
        bill.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        bill.setTaxAmount(tax);
        bill.setDiscountAmount(discount);
        bill.setTotalAmount(total);
        bill.setPaidAmount(BigDecimal.ZERO);
        bill.setBalanceDue(total);
        bill.setStatus(total.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PENDING");

        Bill saved = billRepository.save(bill);
        downstreamClient.notifyInvoiceGenerated(saved);
        return saved;
    }

    public Bill getBillById(Long id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Bill not found with id: " + id));
    }

    public List<Bill> getAllBills(String status) {
        if (status != null && !status.isBlank()) {
            return billRepository.findByStatusOrderByIssuedAtDesc(status.trim().toUpperCase());
        }
        return billRepository.findAll();
    }

    public List<Bill> getBillsByPatient(Long patientId) {
        return billRepository.findByPatientIdOrderByIssuedAtDesc(patientId);
    }

    public Bill getBillByAppointment(Long appointmentId) {
        return billRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new ApiException(404, "Bill not found for appointmentId: " + appointmentId));
    }

    @Transactional
    public Bill processPayment(Long billId, PaymentRequest req) {
        Bill bill = getBillById(billId);
        if ("CANCELLED".equals(bill.getStatus()) || "REFUNDED".equals(bill.getStatus())) {
            throw new ApiException(409, "Cannot accept payment for bill in status: " + bill.getStatus());
        }
        if ("PAID".equals(bill.getStatus())) {
            throw new ApiException(409, "Invoice is already paid in full");
        }
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(400, "Payment amount must be greater than zero");
        }
        if (req.getPaymentMethod() == null || req.getPaymentMethod().isBlank()) {
            throw new ApiException(400, "paymentMethod is required (CASH, CARD, UPI, BANK_TRANSFER, INSURANCE)");
        }
        String method = req.getPaymentMethod().trim().toUpperCase();
        if (!Set.of("CASH", "CARD", "UPI", "BANK_TRANSFER", "INSURANCE").contains(method)) {
            throw new ApiException(400, "Invalid paymentMethod: " + method);
        }

        BigDecimal amount = req.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(bill.getBalanceDue()) > 0) {
            throw new ApiException(400, "Payment amount (" + amount + ") exceeds balance due (" + bill.getBalanceDue() + ")");
        }

        Payment payment = new Payment();
        payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setBill(bill);
        payment.setPatientId(bill.getPatientId());
        payment.setAmount(amount);
        payment.setPaymentMethod(method);
        payment.setTransactionId(req.getTransactionId() != null ? req.getTransactionId() : "TXN-" + System.currentTimeMillis());
        payment.setStatus("COMPLETED");
        payment.setNotes(req.getNotes());
        payment.setPaidAt(LocalDateTime.now());
        Payment savedPayment = paymentRepository.save(payment);

        BigDecimal newPaid = bill.getPaidAmount().add(amount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance = bill.getTotalAmount().subtract(newPaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        bill.setPaidAmount(newPaid);
        bill.setBalanceDue(newBalance);
        bill.setStatus(newBalance.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PARTIALLY_PAID");
        bill.getPayments().add(savedPayment);

        Bill savedBill = billRepository.save(bill);
        downstreamClient.notifyPaymentReceived(savedBill, savedPayment);
        return savedBill;
    }

    @Transactional
    public Bill cancelBill(Long billId) {
        Bill bill = getBillById(billId);
        if (bill.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new ApiException(409, "Cannot cancel a bill with recorded payments; use refund instead");
        }
        bill.setStatus("CANCELLED");
        bill.setBalanceDue(BigDecimal.ZERO);
        return billRepository.save(bill);
    }

    @Transactional
    public Bill refundBill(Long billId, String notes) {
        Bill bill = getBillById(billId);
        if (bill.getPaidAmount().compareTo(BigDecimal.ZERO) == 0) {
            throw new ApiException(409, "No payments recorded on this bill to refund");
        }
        for (Payment p : bill.getPayments()) {
            if ("COMPLETED".equals(p.getStatus())) {
                p.setStatus("REFUNDED");
                p.setNotes(notes != null ? notes : "Refunded");
                paymentRepository.save(p);
            }
        }
        bill.setStatus("REFUNDED");
        bill.setBalanceDue(BigDecimal.ZERO);
        return billRepository.save(bill);
    }

    public List<Payment> getPaymentsByBill(Long billId) {
        getBillById(billId);
        return paymentRepository.findByBillIdOrderByPaidAtDesc(billId);
    }

    public List<Payment> getPaymentsByPatient(Long patientId) {
        return paymentRepository.findByPatientIdOrderByPaidAtDesc(patientId);
    }

    public Map<String, Object> getRevenueSummary() {
        List<Bill> all = billRepository.findAll();
        BigDecimal totalBilled = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        long paidCount = 0;
        long pendingCount = 0;

        for (Bill b : all) {
            if ("CANCELLED".equals(b.getStatus())) continue;
            totalBilled = totalBilled.add(b.getTotalAmount());
            if (!"REFUNDED".equals(b.getStatus())) {
                totalCollected = totalCollected.add(b.getPaidAmount());
                totalOutstanding = totalOutstanding.add(b.getBalanceDue());
            }
            if ("PAID".equals(b.getStatus())) paidCount++;
            if ("PENDING".equals(b.getStatus()) || "PARTIALLY_PAID".equals(b.getStatus())) pendingCount++;
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalBills", all.size());
        summary.put("paidBills", paidCount);
        summary.put("pendingBills", pendingCount);
        summary.put("totalBilledAmount", totalBilled.setScale(2, RoundingMode.HALF_UP));
        summary.put("totalCollectedAmount", totalCollected.setScale(2, RoundingMode.HALF_UP));
        summary.put("totalOutstandingAmount", totalOutstanding.setScale(2, RoundingMode.HALF_UP));
        return summary;
    }
}
