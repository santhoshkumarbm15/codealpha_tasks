package com.hotel.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * PaymentRecord - OOP Model representing a simulated payment transaction.
 *
 * Simulates payment processing without a real payment gateway.
 * Linked to a Booking via bookingId.
 */
public class PaymentRecord {

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public enum PaymentMethod {
        CREDIT_CARD, DEBIT_CARD, UPI, CASH
    }

    public enum TransactionStatus {
        SUCCESS, FAILED, REFUNDED
    }

    // ─── Fields ────────────────────────────────────────────────────────────────
    private String paymentId;
    private String bookingId;
    private double amount;
    private PaymentMethod method;
    private TransactionStatus transactionStatus;
    private String transactionRef;    // Simulated transaction reference number
    private LocalDateTime timestamp;

    // ─── Constructors ──────────────────────────────────────────────────────────
    public PaymentRecord() {}

    public PaymentRecord(String paymentId, String bookingId, double amount,
                         PaymentMethod method, String transactionRef) {
        this.paymentId         = paymentId;
        this.bookingId         = bookingId;
        this.amount            = amount;
        this.method            = method;
        this.transactionStatus = TransactionStatus.SUCCESS;
        this.transactionRef    = transactionRef;
        this.timestamp         = LocalDateTime.now();
    }

    // ─── Static Factory ────────────────────────────────────────────────────────
    public static PaymentRecord simulate(String bookingId, double amount, String methodStr) {
        String paymentId = "PAY-" + System.currentTimeMillis();
        String transRef  = "TXN" + (long)(Math.random() * 9_000_000_000L + 1_000_000_000L);
        PaymentMethod method = switch (methodStr.toUpperCase()) {
            case "UPI"  -> PaymentMethod.UPI;
            case "CASH" -> PaymentMethod.CASH;
            case "DEBIT_CARD" -> PaymentMethod.DEBIT_CARD;
            default     -> PaymentMethod.CREDIT_CARD;
        };
        return new PaymentRecord(paymentId, bookingId, amount, method, transRef);
    }

    // ─── Getters & Setters ─────────────────────────────────────────────────────
    public String getPaymentId()                              { return paymentId; }
    public void   setPaymentId(String paymentId)              { this.paymentId = paymentId; }

    public String getBookingId()                              { return bookingId; }
    public void   setBookingId(String bookingId)              { this.bookingId = bookingId; }

    public double getAmount()                                 { return amount; }
    public void   setAmount(double amount)                    { this.amount = amount; }

    public PaymentMethod getMethod()                          { return method; }
    public void   setMethod(PaymentMethod method)             { this.method = method; }

    public TransactionStatus getTransactionStatus()           { return transactionStatus; }
    public void   setTransactionStatus(TransactionStatus ts)  { this.transactionStatus = ts; }

    public String getTransactionRef()                         { return transactionRef; }
    public void   setTransactionRef(String transactionRef)    { this.transactionRef = transactionRef; }

    public LocalDateTime getTimestamp()                       { return timestamp; }
    public void   setTimestamp(LocalDateTime timestamp)       { this.timestamp = timestamp; }

    public String getTimestampFormatted() {
        return timestamp != null ? timestamp.format(DATETIME_FMT) : "";
    }
}
