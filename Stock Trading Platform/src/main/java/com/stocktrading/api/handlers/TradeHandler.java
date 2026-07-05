package com.stocktrading.api.handlers;

import com.stocktrading.api.JsonUtil;
import com.stocktrading.api.SessionManager;
import com.stocktrading.model.Stock;
import com.stocktrading.model.Transaction;
import com.stocktrading.model.User;
import com.stocktrading.service.MarketEngine;
import com.stocktrading.service.UserManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Handles trade execution endpoints:
 * <ul>
 *   <li>POST /api/trade/buy  — buy N shares of a stock</li>
 *   <li>POST /api/trade/sell — sell N shares of a stock</li>
 * </ul>
 * Request body JSON: {@code {"symbol":"AAPL","quantity":"10"}}
 */
public class TradeHandler extends BaseHandler {

    private final MarketEngine market;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public TradeHandler(SessionManager sessionManager, UserManager userManager, MarketEngine market) {
        super(sessionManager, userManager);
        this.market = market;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { handleOptions(ex); return; }

        if (!"POST".equals(ex.getRequestMethod())) {
            sendError(ex, 405, "POST method required."); return;
        }

        User user = getAuthenticatedUser(ex);
        if (user == null) { sendError(ex, 401, "Authentication required."); return; }

        String path = ex.getRequestURI().getPath();
        Map<String, String> body = JsonUtil.parse(readBody(ex));

        String symbol = body.getOrDefault("symbol", "").trim().toUpperCase();
        String qtyStr = body.getOrDefault("quantity", "0").trim();

        if (symbol.isEmpty()) { sendError(ex, 400, "Stock symbol is required."); return; }

        Stock stock = market.getStock(symbol);
        if (stock == null) { sendError(ex, 404, "Unknown stock symbol: " + symbol); return; }

        try {
            int qty = Integer.parseInt(qtyStr);
            if (qty <= 0) { sendError(ex, 400, "Quantity must be a positive integer."); return; }

            Transaction txn;

            if (path.endsWith("/buy")) {
                txn = user.buyStock(stock, qty);          // synchronized in User.java
            } else if (path.endsWith("/sell")) {
                txn = user.sellStock(stock, qty);         // synchronized in User.java
            } else {
                sendError(ex, 404, "Trade endpoint not found: " + path); return;
            }

            userManager.saveUsers();

            sendJson(ex, 200, JsonUtil.obj(
                    JsonUtil.field("success",     JsonUtil.bool(true)),
                    JsonUtil.field("message",     JsonUtil.str("Trade executed successfully!")),
                    JsonUtil.field("transaction", txnToJson(txn)),
                    JsonUtil.field("newBalance",  JsonUtil.num(user.getCashBalance()))
            ));

        } catch (NumberFormatException e) {
            sendError(ex, 400, "Invalid quantity — must be a whole number.");
        } catch (IllegalArgumentException e) {
            sendError(ex, 400, e.getMessage());
        }
    }

    // ── JSON builder ──────────────────────────────────────────────────────────

    private String txnToJson(Transaction t) {
        return JsonUtil.obj(
                JsonUtil.field("id",           JsonUtil.str(t.getTransactionId())),
                JsonUtil.field("type",         JsonUtil.str(t.getType().name())),
                JsonUtil.field("symbol",       JsonUtil.str(t.getStockSymbol())),
                JsonUtil.field("company",      JsonUtil.str(t.getCompanyName())),
                JsonUtil.field("quantity",     JsonUtil.num(t.getQuantity())),
                JsonUtil.field("price",        JsonUtil.num(t.getPricePerShare())),
                JsonUtil.field("total",        JsonUtil.num(t.getTotalAmount())),
                JsonUtil.field("balanceAfter", JsonUtil.num(t.getBalanceAfter())),
                JsonUtil.field("timestamp",    JsonUtil.str(t.getTimestamp().format(FMT)))
        );
    }
}
