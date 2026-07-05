package com.stocktrading.api.handlers;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serves static files from the {@code web/} directory relative to the working directory.
 * Falls back to {@code index.html} for any unknown path (SPA-friendly routing).
 */
public class StaticFileHandler implements HttpHandler {

    private static final String WEB_ROOT = "web";

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String requestPath = exchange.getRequestURI().getPath();

        // Default: serve index.html for root and unknown routes
        if (requestPath.equals("/") || requestPath.isEmpty()) {
            requestPath = "/index.html";
        }

        // Strip leading slash and resolve against web root
        String relativePath = requestPath.startsWith("/") ? requestPath.substring(1) : requestPath;
        Path filePath = Paths.get(WEB_ROOT).resolve(relativePath).normalize();

        // Security: ensure path stays within web root
        if (!filePath.startsWith(Paths.get(WEB_ROOT).normalize())) {
            sendStatus(exchange, 403, "Forbidden");
            return;
        }

        // If file not found, fall back to index.html (SPA routing)
        if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
            filePath = Paths.get(WEB_ROOT, "index.html");
        }

        if (!Files.exists(filePath)) {
            sendStatus(exchange, 404, "Not Found");
            return;
        }

        byte[]   bytes    = Files.readAllBytes(filePath);
        String   mimeType = resolveMimeType(filePath.toString());

        exchange.getResponseHeaders().set("Content-Type", mimeType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String resolveMimeType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".css"))  return "text/css; charset=utf-8";
        if (path.endsWith(".js"))   return "application/javascript; charset=utf-8";
        if (path.endsWith(".json")) return "application/json";
        if (path.endsWith(".png"))  return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".svg"))  return "image/svg+xml";
        if (path.endsWith(".ico"))  return "image/x-icon";
        if (path.endsWith(".woff2")) return "font/woff2";
        return "text/plain";
    }

    private void sendStatus(HttpExchange ex, int code, String msg) throws IOException {
        byte[] bytes = msg.getBytes();
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }
}
