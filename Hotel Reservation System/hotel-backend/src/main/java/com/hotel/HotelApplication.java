package com.hotel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Hotel Reservation System - Main Application Entry Point
 * CodeAlpha Internship Project
 *
 * Architecture:
 *   HTML + CSS + JavaScript (Frontend)
 *       ↓  REST API
 *   Spring Boot Backend
 *       ↓  File I/O
 *   bookings.txt / rooms.txt
 */
@SpringBootApplication
public class HotelApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("  Hotel Reservation System Started!");
        System.out.println("  Backend: http://localhost:8080");
        System.out.println("  API Docs: http://localhost:8080/api/rooms");
        System.out.println("========================================\n");
    }
}
