package com.stocktrading.api.handlers;

import com.stocktrading.api.JsonUtil;
import com.stocktrading.api.SessionManager;
import com.stocktrading.model.User;
import com.stocktrading.service.UserManager;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Abstract base class for all API handlers.
 * Provides shared utilities: CORS headers, JSON sending, body reading, and authentication.
 */
public abstract class BaseHandler implements HttpHandler {

    protected final SessionManager sessionManager;
    protected final UserManager    userManager;

    protected BaseHandler(SessionManager sessionManager, UserManager userManager) {
        this.sessionManager = sessionManager;
        this.userManager    = userManager;
    }

    // ── Request Utilities ─────────────────────────────────────────────────────

    /** Reads the full request body as a UTF-8 string. */
    protected String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Extracts a query parameter value by name from the URI query string. */
    protected String getQueryParam(HttpExchange ex, String name) {
        String query = ex.getRequestURI().getQuery();
        if (query == null) return null;
        for (String param : query.split("&")) {
            if (param.startsWith(name + "=")) {
                return param.substring(name.length() + 1);
            }
        }
        return null;
    }

    // ── Response Utilities ────────────────────────────────────────────────────

    /** Sends a JSON response with CORS headers. */
    protected void sendJson(HttpExchange ex, int status, String json) throws IOException {
        setCorsHeaders(ex);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** Sends a standard error JSON response. */
    protected void sendError(HttpExchange ex, int status, String message) throws IOException {
        sendJson(ex, status, JsonUtil.error(message));
    }

    /** Handles CORS preflight OPTIONS requests. */
    protected void handleOptions(HttpExchange ex) throws IOException {
        setCorsHeaders(ex);
        ex.sendResponseHeaders(204, -1);
        ex.getResponseBody().close();
    }

    private void setCorsHeaders(HttpExchange ex) {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin",  "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, X-Auth-Token");
    }

    // ── Authentication Utilities ──────────────────────────────────────────────

    /** Extracts the X-Auth-Token header value from the request. */
    protected String getToken(HttpExchange ex) {
        return ex.getRequestHeaders().getFirst("X-Auth-Token");
    }

    /**
     * Resolves the request's auth token to a User object.
     * Returns null if the token is missing or invalid.
     */
    protected User getAuthenticatedUser(HttpExchange ex) {
        String token    = getToken(ex);
        String username = sessionManager.getUsername(token);
        if (username == null) return null;
        return userManager.getUserByUsername(username);
    }

    /**
     * Validates authentication and sends a 401 if unauthenticated.
     * @return true if authenticated, false if 401 was sent
     */
    protected boolean requireAuth(HttpExchange ex) throws IOException {
        if (getAuthenticatedUser(ex) == null) {
            sendError(ex, 401, "Authentication required. Please log in.");
            return false;
        }
        return true;
    }
}
