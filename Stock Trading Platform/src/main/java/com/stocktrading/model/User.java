package com.stocktrading.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a user/trader on the platform.
 * Manages account balance, portfolio holdings and transaction history.
 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String userId;
    private final String username;
    private String       passwordHash;   // simple hash for demo
    private double       cashBalance;
    private final double initialDeposit;

    // Portfolio: symbol → holding
    private final Map<String, PortfolioHolding> portfolio;

    // Full transaction history
    private final List<Transaction> transactionHistory;

    public User(String userId, String username, String password, double initialDeposit) {
        this.userId             = userId;
        this.username           = username;
        this.passwordHash       = simpleHash(password);
        this.cashBalance        = initialDeposit;
        this.initialDeposit     = initialDeposit;
        this.portfolio          = new HashMap<>();
        this.transactionHistory = new ArrayList<>();
    }

    // ── Authentication ────────────────────────────────────────────────────────

    public boolean authenticate(String password) {
        return this.passwordHash.equals(simpleHash(password));
    }

    private String simpleHash(String input) {
        // Simple hash for demonstration (use BCrypt in production)
        int hash = input.hashCode();
        return Integer.toHexString(hash);
    }

    // ── Trading Operations ────────────────────────────────────────────────────

    /**
     * Buys shares of a stock, deducting cost from cash balance.
     * @throws IllegalArgumentException for insufficient funds or invalid qty
     */
    public synchronized Transaction buyStock(Stock stock, int quantity) {
        if (quantity <= 0)
            throw new IllegalArgumentException("Quantity must be positive.");

        double totalCost = stock.getCurrentPrice() * quantity;
        if (totalCost > cashBalance)
            throw new IllegalArgumentException(String.format(
                    "Insufficient funds. Need $%.2f but have $%.2f.", totalCost, cashBalance));

        cashBalance -= totalCost;

        // Update portfolio
        portfolio.compute(stock.getSymbol(), (sym, holding) -> {
            if (holding == null)
                return new PortfolioHolding(sym, stock.getCompanyName(), quantity, stock.getCurrentPrice());
            holding.addShares(quantity, stock.getCurrentPrice());
            return holding;
        });

        Transaction txn = new Transaction(Transaction.Type.BUY, stock.getSymbol(),
                stock.getCompanyName(), quantity, stock.getCurrentPrice(), cashBalance);
        transactionHistory.add(txn);
        return txn;
    }

    /**
     * Sells shares of a stock, crediting proceeds to cash balance.
     * @throws IllegalArgumentException if not enough shares held
     */
    public synchronized Transaction sellStock(Stock stock, int quantity) {
        if (quantity <= 0)
            throw new IllegalArgumentException("Quantity must be positive.");

        PortfolioHolding holding = portfolio.get(stock.getSymbol());
        if (holding == null || holding.getQuantity() < quantity)
            throw new IllegalArgumentException(String.format(
                    "Insufficient shares. You hold %d shares of %s.",
                    holding == null ? 0 : holding.getQuantity(), stock.getSymbol()));

        double proceeds = stock.getCurrentPrice() * quantity;
        holding.removeShares(quantity, stock.getCurrentPrice());
        cashBalance += proceeds;

        // Remove from portfolio map if all shares sold
        if (holding.isEmpty()) {
            portfolio.remove(stock.getSymbol());
        }

        Transaction txn = new Transaction(Transaction.Type.SELL, stock.getSymbol(),
                stock.getCompanyName(), quantity, stock.getCurrentPrice(), cashBalance);
        transactionHistory.add(txn);
        return txn;
    }

    // ── Portfolio Metrics ─────────────────────────────────────────────────────

    /**
     * Calculates total portfolio (equity) market value based on live prices.
     */
    public double getTotalPortfolioValue(Map<String, Stock> marketStocks) {
        double total = 0.0;
        for (Map.Entry<String, PortfolioHolding> entry : portfolio.entrySet()) {
            Stock stock = marketStocks.get(entry.getKey());
            if (stock != null) {
                total += entry.getValue().getMarketValue(stock.getCurrentPrice());
            }
        }
        return total;
    }

    /**
     * Total account net worth = cash + equity value.
     */
    public double getNetWorth(Map<String, Stock> marketStocks) {
        return cashBalance + getTotalPortfolioValue(marketStocks);
    }

    /**
     * Overall P&L since account inception.
     */
    public double getOverallPnL(Map<String, Stock> marketStocks) {
        return getNetWorth(marketStocks) - initialDeposit;
    }

    /**
     * Total unrealized P&L across all holdings.
     */
    public double getTotalUnrealizedPnL(Map<String, Stock> marketStocks) {
        double total = 0.0;
        for (Map.Entry<String, PortfolioHolding> entry : portfolio.entrySet()) {
            Stock stock = marketStocks.get(entry.getKey());
            if (stock != null) {
                total += entry.getValue().getUnrealizedPnL(stock.getCurrentPrice());
            }
        }
        return total;
    }

    /**
     * Total realized P&L from all closed positions.
     */
    public double getTotalRealizedPnL() {
        return portfolio.values().stream()
                .mapToDouble(PortfolioHolding::getRealizedPnL)
                .sum();
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String                       getUserId()            { return userId; }
    public String                       getUsername()          { return username; }
    public double                       getCashBalance()       { return cashBalance; }
    public double                       getInitialDeposit()    { return initialDeposit; }
    public Map<String, PortfolioHolding> getPortfolio()        { return Collections.unmodifiableMap(portfolio); }
    public List<Transaction>            getTransactionHistory(){ return Collections.unmodifiableList(transactionHistory); }

    @Override
    public String toString() {
        return String.format("User[%s | %s | Cash: $%.2f]", userId, username, cashBalance);
    }
}
