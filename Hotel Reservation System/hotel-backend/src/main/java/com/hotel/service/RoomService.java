package com.hotel.service;

import com.hotel.model.Room;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * RoomService - Business logic for room search and availability management.
 *
 * Provides filtered search capabilities:
 *   - By room type (Standard, Deluxe, Suite)
 *   - By price range
 *   - By availability on given dates
 *   - By guest count
 */
@Service
public class RoomService {

    @Autowired
    private FileIOService fileIOService;

    @Autowired
    private BookingService bookingService;

    // ─── Public API ────────────────────────────────────────────────────────────

    /**
     * Returns all rooms from rooms.txt
     */
    public List<Room> getAllRooms() {
        return fileIOService.readAllRooms();
    }

    /**
     * Finds a room by its ID.
     */
    public Optional<Room> getRoomById(String roomId) {
        return fileIOService.readAllRooms()
                .stream()
                .filter(r -> r.getRoomId().equalsIgnoreCase(roomId))
                .findFirst();
    }

    /**
     * Searches for available rooms based on optional filters.
     *
     * @param type      Room type filter (Standard | Deluxe | Suite | null for all)
     * @param checkIn   Check-in date (for availability check)
     * @param checkOut  Check-out date (for availability check)
     * @param minPrice  Minimum price filter (null = no min)
     * @param maxPrice  Maximum price filter (null = no max)
     * @param guests    Minimum guest capacity (null = no filter)
     * @return Filtered list of available rooms
     */
    public List<Room> searchRooms(String type, LocalDate checkIn, LocalDate checkOut,
                                   Double minPrice, Double maxPrice, Integer guests) {

        List<Room> all = fileIOService.readAllRooms();

        // Get occupied room IDs for the requested dates
        List<String> occupiedRoomIds = (checkIn != null && checkOut != null)
                ? bookingService.getOccupiedRoomIds(checkIn, checkOut)
                : List.of();

        return all.stream()
                .filter(r -> r.isAvailable())
                .filter(r -> type == null || type.isEmpty() || r.getType().equalsIgnoreCase(type))
                .filter(r -> minPrice == null || r.getPricePerNight() >= minPrice)
                .filter(r -> maxPrice == null || r.getPricePerNight() <= maxPrice)
                .filter(r -> guests == null || r.getMaxGuests() >= guests)
                .filter(r -> !occupiedRoomIds.contains(r.getRoomId()))
                .collect(Collectors.toList());
    }

    /**
     * Marks a room as unavailable (booked).
     */
    public void markRoomAsBooked(String roomId) {
        fileIOService.updateRoomAvailability(roomId, false);
    }

    /**
     * Marks a room as available again (after cancellation).
     */
    public void markRoomAsAvailable(String roomId) {
        fileIOService.updateRoomAvailability(roomId, true);
    }

    /**
     * Returns count of rooms by type for dashboard stats.
     */
    public long countByType(String type) {
        return fileIOService.readAllRooms()
                .stream()
                .filter(r -> r.getType().equalsIgnoreCase(type))
                .count();
    }

    /**
     * Returns count of available rooms.
     */
    public long countAvailable() {
        return fileIOService.readAllRooms()
                .stream()
                .filter(Room::isAvailable)
                .count();
    }
}
