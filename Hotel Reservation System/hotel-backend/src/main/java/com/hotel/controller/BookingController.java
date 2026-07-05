package com.hotel.controller;

import com.hotel.model.Booking;
import com.hotel.model.Room;
import com.hotel.service.BookingService;
import com.hotel.service.RoomService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/**
 * BookingController - REST API endpoints for reservation management.
 *
 * Endpoints:
 *   POST   /api/bookings           — Create new booking
 *   GET    /api/bookings           — All bookings
 *   GET    /api/bookings/{id}      — Booking by ID
 *   DELETE /api/bookings/{id}      — Cancel booking
 *   GET    /api/bookings/stats     — Booking statistics
 */
@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class BookingController {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private RoomService roomService;

    /**
     * POST /api/bookings
     * Creates a new reservation.
     *
     * Request body (JSON):
     * {
     *   "guestName": "John Doe",
     *   "email": "john@example.com",
     *   "phone": "9876543210",
     *   "roomId": "R006",
     *   "checkIn": "2025-02-10",
     *   "checkOut": "2025-02-15",
     *   "paymentMethod": "CREDIT_CARD"
     * }
     */
    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody Map<String, String> request) {
        try {
            String guestName     = request.get("guestName");
            String email         = request.get("email");
            String phone         = request.get("phone");
            String roomId        = request.get("roomId");
            String paymentMethod = request.get("paymentMethod");

            LocalDate checkIn  = LocalDate.parse(request.get("checkIn"));
            LocalDate checkOut = LocalDate.parse(request.get("checkOut"));

            // Fetch room price
            Optional<Room> roomOpt = roomService.getRoomById(roomId);
            if (roomOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Room not found: " + roomId));
            }

            double pricePerNight = roomOpt.get().getPricePerNight();

            // Create booking
            Booking booking = bookingService.createBooking(
                    guestName, email, phone, roomId,
                    checkIn, checkOut, pricePerNight, paymentMethod
            );

            // Build enriched response
            Map<String, Object> response = buildBookingResponse(booking, roomOpt.get());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Booking failed: " + e.getMessage()));
        }
    }

    /**
     * GET /api/bookings
     * Returns all bookings. Optionally filter by email.
     */
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllBookings(
            @RequestParam(required = false) String email) {

        List<Booking> bookings = (email != null && !email.isEmpty())
                ? bookingService.getBookingsByEmail(email)
                : bookingService.getAllBookings();

        List<Map<String, Object>> enriched = new ArrayList<>();
        for (Booking b : bookings) {
            Optional<Room> room = roomService.getRoomById(b.getRoomId());
            enriched.add(buildBookingResponse(b, room.orElse(null)));
        }

        // Sort: most recent first
        enriched.sort((a, b) -> {
            String ca = (String) a.get("createdAt");
            String cb = (String) b.get("createdAt");
            return cb.compareTo(ca);
        });

        return ResponseEntity.ok(enriched);
    }

    /**
     * GET /api/bookings/{id}
     * Returns a specific booking with room details.
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getBookingById(@PathVariable String id) {
        Optional<Booking> bookingOpt = bookingService.getBookingById(id);
        if (bookingOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Booking booking = bookingOpt.get();
        Optional<Room> room = roomService.getRoomById(booking.getRoomId());
        return ResponseEntity.ok(buildBookingResponse(booking, room.orElse(null)));
    }

    /**
     * DELETE /api/bookings/{id}
     * Cancels a booking.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> cancelBooking(@PathVariable String id) {
        boolean cancelled = bookingService.cancelBooking(id);
        if (!cancelled) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Booking not found or already cancelled."));
        }
        return ResponseEntity.ok(Map.of(
                "message", "Booking " + id + " cancelled successfully.",
                "bookingId", id,
                "status", "CANCELLED"
        ));
    }

    /**
     * GET /api/bookings/stats
     * Returns booking statistics for dashboard.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalBookings",     bookingService.getAllBookings().size());
        stats.put("confirmedBookings", bookingService.getConfirmedCount());
        stats.put("totalRevenue",      bookingService.getTotalRevenue());
        return ResponseEntity.ok(stats);
    }

    // ─── Helper ────────────────────────────────────────────────────────────────

    private Map<String, Object> buildBookingResponse(Booking b, Room room) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("bookingId",      b.getBookingId());
        map.put("guestName",      b.getGuestName());
        map.put("email",          b.getEmail());
        map.put("phone",          b.getPhone());
        map.put("roomId",         b.getRoomId());
        map.put("checkIn",        b.getCheckIn().toString());
        map.put("checkOut",       b.getCheckOut().toString());
        map.put("nights",         b.getNights());
        map.put("status",         b.getStatus().name());
        map.put("paymentStatus",  b.getPaymentStatus().name());
        map.put("totalAmount",    b.getTotalAmount());
        map.put("paymentMethod",  b.getPaymentMethod());
        map.put("createdAt",      b.getCreatedAt().toString());

        if (room != null) {
            map.put("roomType",       room.getType());
            map.put("roomNumber",     room.getRoomNumber());
            map.put("pricePerNight",  room.getPricePerNight());
            map.put("amenities",      room.getAmenities());
            map.put("bedType",        room.getBedType());
        }

        // Simulated transaction reference
        map.put("transactionRef", "TXN" + b.getBookingId().hashCode());

        return map;
    }
}
