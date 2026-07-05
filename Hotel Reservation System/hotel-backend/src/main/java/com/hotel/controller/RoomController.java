package com.hotel.controller;

import com.hotel.model.Room;
import com.hotel.service.RoomService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * RoomController - REST API endpoints for room data.
 *
 * Endpoints:
 *   GET /api/rooms              — All rooms
 *   GET /api/rooms/{id}         — Room by ID
 *   GET /api/rooms/search       — Search with filters
 *   GET /api/rooms/stats        — Room statistics
 */
@RestController
@RequestMapping("/api/rooms")
@CrossOrigin(origins = "*")
public class RoomController {

    @Autowired
    private RoomService roomService;

    /**
     * GET /api/rooms
     * Returns all hotel rooms.
     */
    @GetMapping
    public ResponseEntity<List<Room>> getAllRooms() {
        List<Room> rooms = roomService.getAllRooms();
        return ResponseEntity.ok(rooms);
    }

    /**
     * GET /api/rooms/{id}
     * Returns a specific room by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getRoomById(@PathVariable String id) {
        Optional<Room> room = roomService.getRoomById(id);
        if (room.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(room.get());
    }

    /**
     * GET /api/rooms/search?type=Deluxe&checkIn=2025-01-15&checkOut=2025-01-20&minPrice=3000&maxPrice=8000&guests=2
     * Searches available rooms based on optional filters.
     */
    @GetMapping("/search")
    public ResponseEntity<List<Room>> searchRooms(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Integer guests) {

        List<Room> results = roomService.searchRooms(type, checkIn, checkOut, minPrice, maxPrice, guests);
        return ResponseEntity.ok(results);
    }

    /**
     * GET /api/rooms/stats
     * Returns room statistics for dashboard.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getRoomStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRooms",     roomService.getAllRooms().size());
        stats.put("availableRooms", roomService.countAvailable());
        stats.put("standardRooms",  roomService.countByType("Standard"));
        stats.put("deluxeRooms",    roomService.countByType("Deluxe"));
        stats.put("suiteRooms",     roomService.countByType("Suite"));
        return ResponseEntity.ok(stats);
    }
}
