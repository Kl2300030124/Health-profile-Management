package com.hms.billing.dto;

import java.math.BigDecimal;

public class PaymentRequest {
    private BigDecimal amount;
    private String paymentMethod; // CASH, CARD, UPI, BANK_TRANSFER, INSURANCE
    private String transactionId;
    private String notes;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
