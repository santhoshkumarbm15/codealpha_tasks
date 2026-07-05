package com.hotel.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Booking - OOP Model representing a hotel reservation.
 *
 * Stores all booking details and supports serialization to/from bookings.txt.
 * Status lifecycle: CONFIRMED → CANCELLED
 * PaymentStatus lifecycle: PENDING → PAID
 */
public class Booking {

    public enum Status {
        CONFIRMED, CANCELLED, COMPLETED
    }

    public enum PaymentStatus {
        PENDING, PAID, REFUNDED
    }

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ─── Fields ────────────────────────────────────────────────────────────────
    private String bookingId;
    private String guestName;
    private String email;
    private String phone;
    private String roomId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Status status;
    private PaymentStatus paymentStatus;
    private double totalAmount;
    private String paymentMethod;   // Card | UPI | Cash
    private int nights;
    private LocalDateTime createdAt;

    // ─── Constructors ──────────────────────────────────────────────────────────
    public Booking() {}

    public Booking(String bookingId, String guestName, String email, String phone,
                   String roomId, LocalDate checkIn, LocalDate checkOut,
                   double totalAmount, String paymentMethod) {
        this.bookingId     = bookingId;
        this.guestName     = guestName;
        this.email         = email;
        this.phone         = phone;
        this.roomId        = roomId;
        this.checkIn       = checkIn;
        this.checkOut      = checkOut;
        this.status        = Status.CONFIRMED;
        this.paymentStatus = PaymentStatus.PAID;
        this.totalAmount   = totalAmount;
        this.paymentMethod = paymentMethod;
        this.nights        = (int) checkIn.until(checkOut, java.time.temporal.ChronoUnit.DAYS);
        this.createdAt     = LocalDateTime.now();
    }

    // ─── Static Factory — parse a pipe-delimited line from bookings.txt ───────
    /**
     * Format: BOOKING_ID|GUEST_NAME|EMAIL|PHONE|ROOM_ID|CHECK_IN|CHECK_OUT|STATUS|PAYMENT_STATUS|TOTAL_AMOUNT|PAYMENT_METHOD|NIGHTS|CREATED_AT
     */
    public static Booking fromFileLine(String line) {
        if (line == null || line.trim().isEmpty() || line.startsWith("BOOKING_ID")) return null;
        String[] parts = line.split("\\|", -1);
        if (parts.length < 13) return null;

        Booking b = new Booking();
        b.bookingId     = parts[0].trim();
        b.guestName     = parts[1].trim();
        b.email         = parts[2].trim();
        b.phone         = parts[3].trim();
        b.roomId        = parts[4].trim();
        b.checkIn       = LocalDate.parse(parts[5].trim(), DATE_FMT);
        b.checkOut      = LocalDate.parse(parts[6].trim(), DATE_FMT);
        b.status        = Status.valueOf(parts[7].trim());
        b.paymentStatus = PaymentStatus.valueOf(parts[8].trim());
        b.totalAmount   = Double.parseDouble(parts[9].trim());
        b.paymentMethod = parts[10].trim();
        b.nights        = Integer.parseInt(parts[11].trim());
        b.createdAt     = LocalDateTime.parse(parts[12].trim(), DATETIME_FMT);
        return b;
    }

    /**
     * Serializes this Booking to a pipe-delimited line for bookings.txt.
     */
    public String toFileLine() {
        return String.join("|",
                bookingId,
                guestName,
                email,
                phone,
                roomId,
                checkIn.format(DATE_FMT),
                checkOut.format(DATE_FMT),
                status.name(),
                paymentStatus.name(),
                String.valueOf(totalAmount),
                paymentMethod,
                String.valueOf(nights),
                createdAt.format(DATETIME_FMT)
        );
    }

    // ─── Getters & Setters ─────────────────────────────────────────────────────
    public String getBookingId()                          { return bookingId; }
    public void   setBookingId(String bookingId)          { this.bookingId = bookingId; }

    public String getGuestName()                          { return guestName; }
    public void   setGuestName(String guestName)          { this.guestName = guestName; }

    public String getEmail()                              { return email; }
    public void   setEmail(String email)                  { this.email = email; }

    public String getPhone()                              { return phone; }
    public void   setPhone(String phone)                  { this.phone = phone; }

    public String getRoomId()                             { return roomId; }
    public void   setRoomId(String roomId)                { this.roomId = roomId; }

    public LocalDate getCheckIn()                         { return checkIn; }
    public void   setCheckIn(LocalDate checkIn)           { this.checkIn = checkIn; }

    public LocalDate getCheckOut()                        { return checkOut; }
    public void   setCheckOut(LocalDate checkOut)         { this.checkOut = checkOut; }

    public Status getStatus()                             { return status; }
    public void   setStatus(Status status)                { this.status = status; }

    public PaymentStatus getPaymentStatus()               { return paymentStatus; }
    public void   setPaymentStatus(PaymentStatus ps)      { this.paymentStatus = ps; }

    public double getTotalAmount()                        { return totalAmount; }
    public void   setTotalAmount(double totalAmount)      { this.totalAmount = totalAmount; }

    public String getPaymentMethod()                      { return paymentMethod; }
    public void   setPaymentMethod(String paymentMethod)  { this.paymentMethod = paymentMethod; }

    public int    getNights()                             { return nights; }
    public void   setNights(int nights)                   { this.nights = nights; }

    public LocalDateTime getCreatedAt()                   { return createdAt; }
    public void   setCreatedAt(LocalDateTime createdAt)   { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "Booking{" +
                "bookingId='" + bookingId + '\'' +
                ", guestName='" + guestName + '\'' +
                ", roomId='" + roomId + '\'' +
                ", status=" + status +
                ", totalAmount=" + totalAmount +
                '}';
    }
}
