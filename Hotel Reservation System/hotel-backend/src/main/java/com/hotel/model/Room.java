package com.hotel.model;

import java.util.Arrays;
import java.util.List;

/**
 * Room - OOP Model representing a hotel room.
 *
 * Encapsulates all room attributes with proper getters/setters.
 * Supports room types: Standard, Deluxe, Suite.
 */
public class Room {

    // ─── Fields ────────────────────────────────────────────────────────────────
    private String roomId;
    private String type;           // Standard | Deluxe | Suite
    private double pricePerNight;
    private boolean available;
    private String roomNumber;
    private int floor;
    private String description;
    private List<String> amenities;
    private String bedType;        // Single | Double | Queen | King
    private int maxGuests;

    // ─── Constructors ──────────────────────────────────────────────────────────
    public Room() {}

    public Room(String roomId, String type, double pricePerNight, boolean available,
                String roomNumber, int floor, String description,
                List<String> amenities, String bedType, int maxGuests) {
        this.roomId = roomId;
        this.type = type;
        this.pricePerNight = pricePerNight;
        this.available = available;
        this.roomNumber = roomNumber;
        this.floor = floor;
        this.description = description;
        this.amenities = amenities;
        this.bedType = bedType;
        this.maxGuests = maxGuests;
    }

    // ─── Static Factory — parse a pipe-delimited line from rooms.txt ──────────
    /**
     * Parses a line from rooms.txt file (pipe-separated values).
     * Format: ROOM_ID|TYPE|PRICE|AVAILABLE|ROOM_NUMBER|FLOOR|DESCRIPTION|AMENITIES|BED_TYPE|MAX_GUESTS
     */
    public static Room fromFileLine(String line) {
        if (line == null || line.trim().isEmpty() || line.startsWith("ROOM_ID")) return null;
        String[] parts = line.split("\\|", -1);
        if (parts.length < 10) return null;

        Room room = new Room();
        room.roomId        = parts[0].trim();
        room.type          = parts[1].trim();
        room.pricePerNight = Double.parseDouble(parts[2].trim());
        room.available     = Boolean.parseBoolean(parts[3].trim());
        room.roomNumber    = parts[4].trim();
        room.floor         = Integer.parseInt(parts[5].trim());
        room.description   = parts[6].trim();
        room.amenities     = Arrays.asList(parts[7].trim().split(","));
        room.bedType       = parts[8].trim();
        room.maxGuests     = Integer.parseInt(parts[9].trim());
        return room;
    }

    /**
     * Serializes this Room to a pipe-delimited line for rooms.txt.
     */
    public String toFileLine() {
        return String.join("|",
                roomId,
                type,
                String.valueOf(pricePerNight),
                String.valueOf(available),
                roomNumber,
                String.valueOf(floor),
                description,
                String.join(",", amenities),
                bedType,
                String.valueOf(maxGuests)
        );
    }

    // ─── Getters & Setters ─────────────────────────────────────────────────────
    public String getRoomId()                        { return roomId; }
    public void   setRoomId(String roomId)           { this.roomId = roomId; }

    public String getType()                          { return type; }
    public void   setType(String type)               { this.type = type; }

    public double getPricePerNight()                 { return pricePerNight; }
    public void   setPricePerNight(double p)         { this.pricePerNight = p; }

    public boolean isAvailable()                     { return available; }
    public void   setAvailable(boolean available)    { this.available = available; }

    public String getRoomNumber()                    { return roomNumber; }
    public void   setRoomNumber(String roomNumber)   { this.roomNumber = roomNumber; }

    public int    getFloor()                         { return floor; }
    public void   setFloor(int floor)                { this.floor = floor; }

    public String getDescription()                   { return description; }
    public void   setDescription(String description) { this.description = description; }

    public List<String> getAmenities()               { return amenities; }
    public void   setAmenities(List<String> a)       { this.amenities = a; }

    public String getBedType()                       { return bedType; }
    public void   setBedType(String bedType)         { this.bedType = bedType; }

    public int    getMaxGuests()                     { return maxGuests; }
    public void   setMaxGuests(int maxGuests)        { this.maxGuests = maxGuests; }

    @Override
    public String toString() {
        return "Room{" +
                "roomId='" + roomId + '\'' +
                ", type='" + type + '\'' +
                ", pricePerNight=" + pricePerNight +
                ", available=" + available +
                ", roomNumber='" + roomNumber + '\'' +
                '}';
    }
}
