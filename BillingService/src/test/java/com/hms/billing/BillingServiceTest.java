package com.hms.billing;

import com.hms.billing.client.DownstreamClient;
import com.hms.billing.dto.CreateBillRequest;
import com.hms.billing.dto.PaymentRequest;
import com.hms.billing.model.Bill;
import com.hms.billing.model.Payment;
import com.hms.billing.repository.BillRepository;
import com.hms.billing.repository.PaymentRepository;
import com.hms.billing.service.BillingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BillingServiceTest {

    private BillRepository billRepository;
    private PaymentRepository paymentRepository;
    private DownstreamClient downstreamClient;
    private BillingService billingService;

    @BeforeEach
    void setUp() {
        billRepository = Mockito.mock(BillRepository.class);
        paymentRepository = Mockito.mock(PaymentRepository.class);
        downstreamClient = Mockito.mock(DownstreamClient.class);
        billingService = new BillingService(billRepository, paymentRepository, downstreamClient);
    }

    @Test
    void createAndPayBillUpdatesBalancesAndStatus() {
        when(billRepository.save(any(Bill.class))).thenAnswer(inv -> {
            Bill b = inv.getArgument(0);
            if (b.getId() == null) b.setId(41L);
            return b;
        });
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(81L);
            return p;
        });

        CreateBillRequest.ItemDto item = new CreateBillRequest.ItemDto();
        item.setDescription("Cardiology Consultation");
        item.setCategory("CONSULTATION");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("800.00"));

        CreateBillRequest req = new CreateBillRequest();
        req.setPatientId(1L);
        req.setPatientEmail("rohan@example.com");
        req.setTaxAmount(new BigDecimal("40.00"));
        req.setDiscountAmount(new BigDecimal("40.00"));
        req.setItems(List.of(item));

        Bill created = billingService.createBill(req);
        assertEquals(new BigDecimal("800.00"), created.getTotalAmount());
        assertEquals("PENDING", created.getStatus());

        when(billRepository.findById(41L)).thenReturn(Optional.of(created));

        PaymentRequest partial = new PaymentRequest();
        partial.setAmount(new BigDecimal("300.00"));
        partial.setPaymentMethod("UPI");
        Bill afterPartial = billingService.processPayment(41L, partial);
        assertEquals("PARTIALLY_PAID", afterPartial.getStatus());
        assertEquals(new BigDecimal("500.00"), afterPartial.getBalanceDue());

        PaymentRequest full = new PaymentRequest();
        full.setAmount(new BigDecimal("500.00"));
        full.setPaymentMethod("CARD");
        Bill afterFull = billingService.processPayment(41L, full);
        assertEquals("PAID", afterFull.getStatus());
        assertEquals(new BigDecimal("0.00"), afterFull.getBalanceDue());
    }
}
