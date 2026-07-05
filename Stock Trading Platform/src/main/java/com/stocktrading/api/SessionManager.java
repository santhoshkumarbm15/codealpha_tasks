package com.stocktrading.api;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory session store mapping UUID auth tokens to usernames.
 * Thread-safe via ConcurrentHashMap — safe for multi-threaded HTTP server use.
 */
public class SessionManager {

    private final ConcurrentHashMap<String, String> sessions = new ConcurrentHashMap<>();

    /**
     * Creates a new session for the given username.
     * Any previous session for that user is invalidated first (single-device model).
     *
     * @return the new session token (UUID without hyphens)
     */
    public String createSession(String username) {
        // Remove any stale session for this user
        sessions.entrySet().removeIf(e -> e.getValue().equalsIgnoreCase(username));
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, username);
        return token;
    }

    /**
     * Returns the username associated with a token, or null if invalid/expired.
     */
    public String getUsername(String token) {
        return (token == null) ? null : sessions.get(token);
    }

    /**
     * Invalidates (removes) the session for the given token.
     */
    public void invalidate(String token) {
        if (token != null) sessions.remove(token);
    }

    /**
     * Returns true if the token maps to an active session.
     */
    public boolean isValid(String token) {
        return token != null && sessions.containsKey(token);
    }
}
