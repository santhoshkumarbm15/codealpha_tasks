package com.stocktrading.model;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a holding in the user's portfolio.
 * Tracks shares owned, average cost basis, and realized/unrealized P&L.
 */
public class PortfolioHolding implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String stockSymbol;
    private final String companyName;
    private int    quantity;
    private double averageCostBasis;   // weighted average purchase price
    private double totalInvested;
    private double realizedPnL;        // profit/loss from sold shares

    public PortfolioHolding(String stockSymbol, String companyName,
                            int quantity, double purchasePrice) {
        this.stockSymbol     = stockSymbol;
        this.companyName     = companyName;
        this.quantity        = quantity;
        this.averageCostBasis = purchasePrice;
        this.totalInvested   = quantity * purchasePrice;
        this.realizedPnL     = 0.0;
    }

    /**
     * Adds more shares (BUY), updating the weighted average cost basis.
     */
    public void addShares(int qty, double pricePerShare) {
        double newTotal = totalInvested + (qty * pricePerShare);
        quantity        += qty;
        totalInvested    = newTotal;
        averageCostBasis = newTotal / quantity;
    }

    /**
     * Removes shares (SELL), calculating realized P&L.
     * @return realized profit or loss
     * @throws IllegalArgumentException if quantity is insufficient
     */
    public double removeShares(int qty, double pricePerShare) {
        if (qty > quantity) {
            throw new IllegalArgumentException(
                    "Cannot sell " + qty + " shares; only " + quantity + " held.");
        }
        double costOfSoldShares = qty * averageCostBasis;
        double saleRevenue      = qty * pricePerShare;
        double pnl              = saleRevenue - costOfSoldShares;

        realizedPnL   += pnl;
        totalInvested -= costOfSoldShares;
        quantity      -= qty;

        return pnl;
    }

    /**
     * Calculates unrealized P&L based on current market price.
     */
    public double getUnrealizedPnL(double currentPrice) {
        return (currentPrice - averageCostBasis) * quantity;
    }

    /**
     * Calculates current market value of the holding.
     */
    public double getMarketValue(double currentPrice) {
        return quantity * currentPrice;
    }

    public boolean isEmpty() { return quantity == 0; }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getStockSymbol()    { return stockSymbol; }
    public String getCompanyName()    { return companyName; }
    public int    getQuantity()       { return quantity; }
    public double getAverageCostBasis() { return averageCostBasis; }
    public double getTotalInvested()  { return totalInvested; }
    public double getRealizedPnL()    { return realizedPnL; }

    @Override
    public String toString() {
        return String.format("%-6s | %-28s | Qty: %5d | Avg Cost: $%8.2f | Invested: $%10.2f",
                stockSymbol, companyName, quantity, averageCostBasis, totalInvested);
    }
}
