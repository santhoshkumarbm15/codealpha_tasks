package com.stocktrading.api;

import com.stocktrading.api.handlers.*;
import com.stocktrading.service.MarketEngine;
import com.stocktrading.service.UserManager;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Configures and starts the Java HTTP server on port 8080.
 * Registers all API route handlers and the static file handler for the frontend.
 *
 * <p>Context routing (longest prefix wins in HttpServer):
 * <pre>
 *   /api/auth/*        → AuthHandler
 *   /api/market/*      → MarketHandler
 *   /api/trade/*       → TradeHandler
 *   /api/portfolio     → PortfolioHandler
 *   /api/transactions  → PortfolioHandler
 *   /api/performance   → PortfolioHandler
 *   /                  → StaticFileHandler  (serves web/ directory)
 * </pre>
 */
public class StockServer {

    private static final int    PORT   = 8080;
    private final        HttpServer server;

    public StockServer(MarketEngine market, UserManager userManager) throws IOException {
        // Shared session store
        SessionManager sessions = new SessionManager();

        // Instantiate handlers
        AuthHandler      authHandler      = new AuthHandler(sessions, userManager);
        MarketHandler    marketHandler    = new MarketHandler(sessions, userManager, market);
        TradeHandler     tradeHandler     = new TradeHandler(sessions, userManager, market);
        PortfolioHandler portfolioHandler = new PortfolioHandler(sessions, userManager, market);
        StaticFileHandler staticHandler   = new StaticFileHandler();

        // Create server with thread pool
        server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        // API routes (registered before "/" so they take priority)
        server.createContext("/api/auth",        authHandler);
        server.createContext("/api/market",      marketHandler);
        server.createContext("/api/trade",       tradeHandler);
        server.createContext("/api/portfolio",   portfolioHandler);
        server.createContext("/api/transactions",portfolioHandler);
        server.createContext("/api/performance", portfolioHandler);

        // Static file serving (must be last — "/" matches everything unhandled)
        server.createContext("/", staticHandler);
    }

    /** Starts the server and prints the URL to the console. */
    public void start() {
        server.start();
        System.out.println();
        System.out.println("  ╔══════════════════════════════════════════════╗");
        System.out.println("  ║      StockTrade Pro — Web Server Ready       ║");
        System.out.println("  ╠══════════════════════════════════════════════╣");
        System.out.println("  ║   URL : http://localhost:" + PORT + "                  ║");
        System.out.println("  ║   Open the URL in your browser to start!     ║");
        System.out.println("  ║   Press Ctrl+C to shut down the server.      ║");
        System.out.println("  ╚══════════════════════════════════════════════╝");
        System.out.println();
    }

    /** Gracefully stops the server. */
    public void stop() {
        server.stop(1);
        System.out.println("  Server stopped.");
    }
}
