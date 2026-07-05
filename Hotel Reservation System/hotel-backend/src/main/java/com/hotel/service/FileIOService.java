package com.hotel.service;

import com.hotel.model.Booking;
import com.hotel.model.Room;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * FileIOService - Handles all File I/O operations for the Hotel Reservation System.
 *
 * Reads and writes Room and Booking data to plain-text .txt files using
 * pipe-separated values (CSV-style). This is the data persistence layer.
 *
 * Files:
 *   data/rooms.txt    — Room inventory
 *   data/bookings.txt — All reservations
 */
@Service
public class FileIOService {

    private static final Logger log = Logger.getLogger(FileIOService.class.getName());

    @Value("${hotel.data.rooms-file:data/rooms.txt}")
    private String roomsFilePath;

    @Value("${hotel.data.bookings-file:data/bookings.txt}")
    private String bookingsFilePath;

    // ─── Room File Operations ──────────────────────────────────────────────────

    /**
     * Reads all rooms from rooms.txt
     */
    public List<Room> readAllRooms() {
        List<Room> rooms = new ArrayList<>();
        Path path = Paths.get(roomsFilePath);

        if (!Files.exists(path)) {
            log.warning("rooms.txt not found at: " + path.toAbsolutePath());
            return rooms;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(path.toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Room room = Room.fromFileLine(line);
                if (room != null) {
                    rooms.add(room);
                }
            }
            log.info("Loaded " + rooms.size() + " rooms from " + roomsFilePath);
        } catch (IOException e) {
            log.severe("Error reading rooms file: " + e.getMessage());
        }
        return rooms;
    }

    /**
     * Writes all rooms back to rooms.txt (full overwrite).
     */
    public void writeAllRooms(List<Room> rooms) {
        Path path = Paths.get(roomsFilePath);
        ensureParentDirExists(path);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path.toFile(), false))) {
            writer.write("ROOM_ID|TYPE|PRICE_PER_NIGHT|AVAILABLE|ROOM_NUMBER|FLOOR|DESCRIPTION|AMENITIES|BED_TYPE|MAX_GUESTS");
            writer.newLine();
            for (Room room : rooms) {
                writer.write(room.toFileLine());
                writer.newLine();
            }
            log.info("Saved " + rooms.size() + " rooms to " + roomsFilePath);
        } catch (IOException e) {
            log.severe("Error writing rooms file: " + e.getMessage());
        }
    }

    /**
     * Updates a single room's availability in rooms.txt.
     */
    public void updateRoomAvailability(String roomId, boolean available) {
        List<Room> rooms = readAllRooms();
        for (Room room : rooms) {
            if (room.getRoomId().equals(roomId)) {
                room.setAvailable(available);
                break;
            }
        }
        writeAllRooms(rooms);
        log.info("Updated room " + roomId + " availability to: " + available);
    }

    // ─── Booking File Operations ───────────────────────────────────────────────

    /**
     * Reads all bookings from bookings.txt
     */
    public List<Booking> readAllBookings() {
        List<Booking> bookings = new ArrayList<>();
        Path path = Paths.get(bookingsFilePath);

        if (!Files.exists(path)) {
            log.warning("bookings.txt not found at: " + path.toAbsolutePath());
            return bookings;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(path.toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Booking booking = Booking.fromFileLine(line);
                if (booking != null) {
                    bookings.add(booking);
                }
            }
            log.info("Loaded " + bookings.size() + " bookings from " + bookingsFilePath);
        } catch (IOException e) {
            log.severe("Error reading bookings file: " + e.getMessage());
        }
        return bookings;
    }

    /**
     * Appends a new booking to bookings.txt.
     */
    public void appendBooking(Booking booking) {
        Path path = Paths.get(bookingsFilePath);
        ensureParentDirExists(path);

        // Write header if file doesn't exist or is empty
        if (!Files.exists(path) || isFileEmpty(path)) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(path.toFile(), false))) {
                writer.write("BOOKING_ID|GUEST_NAME|EMAIL|PHONE|ROOM_ID|CHECK_IN|CHECK_OUT|STATUS|PAYMENT_STATUS|TOTAL_AMOUNT|PAYMENT_METHOD|NIGHTS|CREATED_AT");
                writer.newLine();
            } catch (IOException e) {
                log.severe("Error writing bookings header: " + e.getMessage());
            }
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path.toFile(), true))) {
            writer.write(booking.toFileLine());
            writer.newLine();
            log.info("Appended booking: " + booking.getBookingId());
        } catch (IOException e) {
            log.severe("Error appending booking: " + e.getMessage());
        }
    }

    /**
     * Updates a booking's status in bookings.txt (full file rewrite).
     */
    public void updateBookingStatus(String bookingId, Booking.Status newStatus, Booking.PaymentStatus paymentStatus) {
        List<Booking> bookings = readAllBookings();
        for (Booking b : bookings) {
            if (b.getBookingId().equals(bookingId)) {
                b.setStatus(newStatus);
                b.setPaymentStatus(paymentStatus);
                break;
            }
        }
        writeAllBookings(bookings);
        log.info("Updated booking " + bookingId + " status to: " + newStatus);
    }

    /**
     * Writes all bookings back to bookings.txt (full overwrite).
     */
    public void writeAllBookings(List<Booking> bookings) {
        Path path = Paths.get(bookingsFilePath);
        ensureParentDirExists(path);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path.toFile(), false))) {
            writer.write("BOOKING_ID|GUEST_NAME|EMAIL|PHONE|ROOM_ID|CHECK_IN|CHECK_OUT|STATUS|PAYMENT_STATUS|TOTAL_AMOUNT|PAYMENT_METHOD|NIGHTS|CREATED_AT");
            writer.newLine();
            for (Booking booking : bookings) {
                writer.write(booking.toFileLine());
                writer.newLine();
            }
            log.info("Saved " + bookings.size() + " bookings to " + bookingsFilePath);
        } catch (IOException e) {
            log.severe("Error writing bookings file: " + e.getMessage());
        }
    }

    // ─── Utility Methods ───────────────────────────────────────────────────────

    private void ensureParentDirExists(Path path) {
        if (path.getParent() != null && !Files.exists(path.getParent())) {
            try {
                Files.createDirectories(path.getParent());
                log.info("Created directory: " + path.getParent());
            } catch (IOException e) {
                log.severe("Could not create directory: " + e.getMessage());
            }
        }
    }

    private boolean isFileEmpty(Path path) {
        try {
            return Files.size(path) == 0;
        } catch (IOException e) {
            return true;
        }
    }
}
