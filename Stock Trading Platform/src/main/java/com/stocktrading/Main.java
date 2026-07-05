package com.stocktrading;

import com.stocktrading.api.StockServer;
import com.stocktrading.service.MarketEngine;
import com.stocktrading.service.UserManager;

import java.io.IOException;

/**
 * StockTrade Pro — Application Entry Point (Web Server Edition)
 *
 * Starts the market engine (price simulation) and HTTP server.
 * Open http://localhost:8080 in your browser after launch.
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("  Starting StockTrade Pro ...");

        // Initialize core services
        MarketEngine market  = new MarketEngine();
        UserManager  userMgr = new UserManager();

        // Open the market (starts background price simulation)
        market.openMarket();

        // Start the HTTP server
        StockServer server;
        try {
            server = new StockServer(market, userMgr);
            server.start();
        } catch (IOException e) {
            System.err.println("  [FATAL] Could not start server: " + e.getMessage());
            System.err.println("  Is port 8080 already in use? Try closing other applications.");
            market.closeMarket();
            return;
        }

        // Register shutdown hook for clean exit on Ctrl+C
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n  Shutting down gracefully...");
            market.closeMarket();
            userMgr.saveUsers();
            server.stop();
        }, "shutdown-hook"));

        // Keep the main thread alive indefinitely
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
