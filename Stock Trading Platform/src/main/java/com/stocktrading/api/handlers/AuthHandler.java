package com.stocktrading.api.handlers;

import com.stocktrading.api.JsonUtil;
import com.stocktrading.api.SessionManager;
import com.stocktrading.model.User;
import com.stocktrading.service.UserManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

/**
 * Handles all authentication endpoints:
 * <ul>
 *   <li>POST /api/auth/login    — validate credentials, create session</li>
 *   <li>POST /api/auth/register — create new account, create session</li>
 *   <li>POST /api/auth/logout   — invalidate session token</li>
 *   <li>GET  /api/auth/me       — return current user info (token check)</li>
 * </ul>
 */
public class AuthHandler extends BaseHandler {

    public AuthHandler(SessionManager sessionManager, UserManager userManager) {
        super(sessionManager, userManager);
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { handleOptions(ex); return; }

        String path = ex.getRequestURI().getPath();

        if      (path.endsWith("/login"))    handleLogin(ex);
        else if (path.endsWith("/register")) handleRegister(ex);
        else if (path.endsWith("/logout"))   handleLogout(ex);
        else if (path.endsWith("/me"))       handleMe(ex);
        else sendError(ex, 404, "Auth endpoint not found: " + path);
    }

    // ── /api/auth/login ───────────────────────────────────────────────────────

    private void handleLogin(HttpExchange ex) throws IOException {
        if (!"POST".equals(ex.getRequestMethod())) { sendError(ex, 405, "POST required"); return; }

        Map<String, String> body     = JsonUtil.parse(readBody(ex));
        String              username = body.get("username");
        String              password = body.get("password");

        if (username == null || username.isBlank()) { sendError(ex, 400, "Username is required."); return; }
        if (password == null || password.isBlank()) { sendError(ex, 400, "Password is required."); return; }

        try {
            User   user  = userManager.login(username, password);
            String token = sessionManager.createSession(user.getUsername());
            sendJson(ex, 200, buildUserJson(user, token));
        } catch (IllegalArgumentException e) {
            sendError(ex, 401, e.getMessage());
        }
    }

    // ── /api/auth/register ────────────────────────────────────────────────────

    private void handleRegister(HttpExchange ex) throws IOException {
        if (!"POST".equals(ex.getRequestMethod())) { sendError(ex, 405, "POST required"); return; }

        Map<String, String> body       = JsonUtil.parse(readBody(ex));
        String              username   = body.get("username");
        String              password   = body.get("password");
        String              depositStr = body.getOrDefault("deposit", "10000");

        if (username == null || username.isBlank()) { sendError(ex, 400, "Username is required."); return; }
        if (password == null || password.length() < 4) { sendError(ex, 400, "Password must be at least 4 characters."); return; }

        try {
            double deposit = Double.parseDouble(depositStr);
            User   user    = userManager.register(username, password, deposit);
            String token   = sessionManager.createSession(user.getUsername());
            sendJson(ex, 201, buildUserJson(user, token));
        } catch (NumberFormatException e) {
            sendError(ex, 400, "Invalid deposit amount.");
        } catch (IllegalArgumentException e) {
            sendError(ex, 400, e.getMessage());
        }
    }

    // ── /api/auth/logout ──────────────────────────────────────────────────────

    private void handleLogout(HttpExchange ex) throws IOException {
        sessionManager.invalidate(getToken(ex));
        sendJson(ex, 200, JsonUtil.obj(JsonUtil.field("success", JsonUtil.bool(true)),
                                       JsonUtil.field("message", JsonUtil.str("Logged out successfully."))));
    }

    // ── /api/auth/me ──────────────────────────────────────────────────────────

    private void handleMe(HttpExchange ex) throws IOException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { sendError(ex, 401, "Not authenticated."); return; }
        sendJson(ex, 200, buildUserJson(user, getToken(ex)));
    }

    // ── JSON builder ──────────────────────────────────────────────────────────

    private String buildUserJson(User user, String token) {
        return JsonUtil.obj(
                JsonUtil.field("success",        JsonUtil.bool(true)),
                JsonUtil.field("token",          JsonUtil.str(token)),
                JsonUtil.field("username",       JsonUtil.str(user.getUsername())),
                JsonUtil.field("userId",         JsonUtil.str(user.getUserId())),
                JsonUtil.field("cashBalance",    JsonUtil.num(user.getCashBalance())),
                JsonUtil.field("initialDeposit", JsonUtil.num(user.getInitialDeposit()))
        );
    }
}
