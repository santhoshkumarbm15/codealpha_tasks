package com.hotel.service;

import com.hotel.model.Booking;
import com.hotel.model.PaymentRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * BookingService - Core business logic for creating, cancelling, and managing reservations.
 *
 * Orchestrates:
 *   1. Booking creation with unique ID generation
 *   2. Payment simulation via PaymentRecord
 *   3. File persistence via FileIOService
 *   4. Conflict detection (double-booking prevention)
 */
@Service
public class BookingService {

    @Autowired
    private FileIOService fileIOService;

    // ─── Public API ────────────────────────────────────────────────────────────

    /**
     * Creates a new booking after validating availability.
     *
     * @return The created Booking object, or null if room unavailable for dates
     */
    public Booking createBooking(String guestName, String email, String phone,
                                  String roomId, LocalDate checkIn, LocalDate checkOut,
                                  double pricePerNight, String paymentMethod) {

        // Validate dates
        if (checkIn.isEqual(checkOut) || checkIn.isAfter(checkOut)) {
            throw new IllegalArgumentException("Check-out must be after check-in.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Check-in cannot be in the past.");
        }

        // Check for conflicting bookings
        List<String> occupied = getOccupiedRoomIds(checkIn, checkOut);
        if (occupied.contains(roomId)) {
            throw new IllegalStateException("Room " + roomId + " is already booked for the selected dates.");
        }

        // Calculate total
        long nights      = checkIn.until(checkOut, java.time.temporal.ChronoUnit.DAYS);
        double total     = pricePerNight * nights;

        // Generate booking ID
        String bookingId = "BK-" + System.currentTimeMillis();

        // Simulate payment
        PaymentRecord payment = PaymentRecord.simulate(bookingId, total, paymentMethod);

        // Create booking object
        Booking booking = new Booking(bookingId, guestName, email, phone,
                roomId, checkIn, checkOut, total, paymentMethod);

        // Persist to bookings.txt
        fileIOService.appendBooking(booking);

        return booking;
    }

    /**
     * Cancels an existing booking by ID.
     * Updates status in bookings.txt and re-enables room availability.
     *
     * @return true if cancelled successfully, false if not found or already cancelled
     */
    public boolean cancelBooking(String bookingId) {
        Optional<Booking> opt = getBookingById(bookingId);
        if (opt.isEmpty()) return false;

        Booking booking = opt.get();
        if (booking.getStatus() == Booking.Status.CANCELLED) return false;

        // Update status in file
        fileIOService.updateBookingStatus(bookingId, Booking.Status.CANCELLED, Booking.PaymentStatus.REFUNDED);

        return true;
    }

    /**
     * Returns all bookings from bookings.txt
     */
    public List<Booking> getAllBookings() {
        return fileIOService.readAllBookings();
    }

    /**
     * Finds a booking by its ID.
     */
    public Optional<Booking> getBookingById(String bookingId) {
        return fileIOService.readAllBookings()
                .stream()
                .filter(b -> b.getBookingId().equals(bookingId))
                .findFirst();
    }

    /**
     * Finds bookings by guest email.
     */
    public List<Booking> getBookingsByEmail(String email) {
        return fileIOService.readAllBookings()
                .stream()
                .filter(b -> b.getEmail().equalsIgnoreCase(email))
                .collect(Collectors.toList());
    }

    /**
     * Returns IDs of rooms that are booked (CONFIRMED) overlapping with the given date range.
     * Used to prevent double-booking.
     */
    public List<String> getOccupiedRoomIds(LocalDate checkIn, LocalDate checkOut) {
        return fileIOService.readAllBookings()
                .stream()
                .filter(b -> b.getStatus() == Booking.Status.CONFIRMED)
                .filter(b -> datesOverlap(b.getCheckIn(), b.getCheckOut(), checkIn, checkOut))
                .map(Booking::getRoomId)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * Statistics: total revenue from CONFIRMED bookings.
     */
    public double getTotalRevenue() {
        return fileIOService.readAllBookings()
                .stream()
                .filter(b -> b.getStatus() == Booking.Status.CONFIRMED)
                .mapToDouble(Booking::getTotalAmount)
                .sum();
    }

    /**
     * Statistics: total count of confirmed bookings.
     */
    public long getConfirmedCount() {
        return fileIOService.readAllBookings()
                .stream()
                .filter(b -> b.getStatus() == Booking.Status.CONFIRMED)
                .count();
    }

    // ─── Private Helpers ───────────────────────────────────────────────────────

    /**
     * Returns true if date ranges [s1, e1) and [s2, e2) overlap.
     */
    private boolean datesOverlap(LocalDate s1, LocalDate e1, LocalDate s2, LocalDate e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }
}
