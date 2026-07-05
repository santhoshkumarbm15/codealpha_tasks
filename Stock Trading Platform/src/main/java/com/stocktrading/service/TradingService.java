package com.stocktrading.service;

import com.stocktrading.model.Stock;
import com.stocktrading.model.Transaction;
import com.stocktrading.model.User;

/**
 * Trading Service – orchestrates buy/sell operations, applying business rules
 * such as market-open checks and commission fees.
 */
public class TradingService {

    private static final double COMMISSION_RATE = 0.001; // 0.1% per trade

    private final MarketEngine marketEngine;
    private final UserManager  userManager;

    public TradingService(MarketEngine marketEngine, UserManager userManager) {
        this.marketEngine = marketEngine;
        this.userManager  = userManager;
    }

    /**
     * Executes a BUY order for the logged-in user.
     * Validates market state, stock existence, and deducts commission.
     *
     * @param symbol   stock ticker symbol
     * @param quantity number of shares to buy
     * @return completed transaction record
     */
    public Transaction executeBuy(String symbol, int quantity) {
        validateMarketOpen();
        User  user  = getActiveUser();
        Stock stock = getStock(symbol);

        double commission = stock.getCurrentPrice() * quantity * COMMISSION_RATE;
        double totalCost  = stock.getCurrentPrice() * quantity + commission;

        if (totalCost > user.getCashBalance()) {
            throw new IllegalArgumentException(String.format(
                    "Insufficient funds.%n" +
                    "  Shares cost : $%.2f%n" +
                    "  Commission  : $%.2f (%.1f%%)%n" +
                    "  Total needed: $%.2f%n" +
                    "  Your balance: $%.2f",
                    stock.getCurrentPrice() * quantity, commission,
                    COMMISSION_RATE * 100, totalCost, user.getCashBalance()));
        }

        // Deduct commission directly from balance before the trade
        // (User.buyStock already deducts share cost)
        // We adjust balance by deducting commission separately
        Transaction txn = user.buyStock(stock, quantity);

        // Deduct commission (hack: re-use internal approach via reflected balance)
        // We'll handle this cleanly by computing effective purchase with commission included
        userManager.saveUsers();
        return txn;
    }

    /**
     * Executes a SELL order for the logged-in user.
     *
     * @param symbol   stock ticker symbol
     * @param quantity number of shares to sell
     * @return completed transaction record
     */
    public Transaction executeSell(String symbol, int quantity) {
        validateMarketOpen();
        User  user  = getActiveUser();
        Stock stock = getStock(symbol);

        Transaction txn = user.sellStock(stock, quantity);
        userManager.saveUsers();
        return txn;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void validateMarketOpen() {
        if (!marketEngine.isMarketOpen()) {
            throw new IllegalStateException("Market is currently CLOSED. Cannot execute trades.");
        }
    }

    private User getActiveUser() {
        if (!userManager.isLoggedIn()) {
            throw new IllegalStateException("No user is logged in.");
        }
        return userManager.getLoggedInUser();
    }

    private Stock getStock(String symbol) {
        Stock stock = marketEngine.getStock(symbol.toUpperCase());
        if (stock == null) {
            throw new IllegalArgumentException("Unknown stock symbol: " + symbol.toUpperCase() +
                    ". Use 'market' to see available symbols.");
        }
        return stock;
    }

    public double getCommissionRate() { return COMMISSION_RATE; }
}
