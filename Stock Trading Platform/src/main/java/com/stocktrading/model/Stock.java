package com.stocktrading.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents a stock in the trading platform.
 * Encapsulates stock data and simulates real-time price fluctuations.
 */
public class Stock implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String symbol;
    private final String companyName;
    private double currentPrice;
    private double openPrice;
    private double highPrice;
    private double lowPrice;
    private long volume;
    private double change;
    private double changePercent;
    private final List<Double> priceHistory;
    private final String sector;

    private static final Random random = new Random();

    // Volatility factor per stock (realistic simulation)
    private final double volatility;

    public Stock(String symbol, String companyName, double initialPrice, String sector, double volatility) {
        this.symbol = symbol;
        this.companyName = companyName;
        this.currentPrice = initialPrice;
        this.openPrice = initialPrice;
        this.highPrice = initialPrice;
        this.lowPrice = initialPrice;
        this.volume = 0;
        this.change = 0.0;
        this.changePercent = 0.0;
        this.sector = sector;
        this.volatility = volatility;
        this.priceHistory = new ArrayList<>();
        this.priceHistory.add(initialPrice);
    }

    /**
     * Simulates a realistic price fluctuation using random walk with drift.
     */
    public void simulatePriceChange() {
        double drift = 0.0001; // slight upward bias
        double randomFactor = (random.nextGaussian() * volatility) + drift;
        double newPrice = currentPrice * (1 + randomFactor);

        // Prevent price from going below $0.01
        newPrice = Math.max(0.01, newPrice);
        newPrice = Math.round(newPrice * 100.0) / 100.0;

        change = newPrice - openPrice;
        changePercent = (change / openPrice) * 100;

        currentPrice = newPrice;
        highPrice = Math.max(highPrice, currentPrice);
        lowPrice = Math.min(lowPrice, currentPrice);

        // Simulate random volume spike
        volume += (long) (random.nextInt(100000) + 10000);

        priceHistory.add(currentPrice);
        // Keep only last 50 data points
        if (priceHistory.size() > 50) {
            priceHistory.remove(0);
        }
    }

    /**
     * Resets daily open data.
     */
    public void resetDailyData() {
        this.openPrice = currentPrice;
        this.highPrice = currentPrice;
        this.lowPrice = currentPrice;
        this.volume = 0;
        this.change = 0.0;
        this.changePercent = 0.0;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getSymbol()          { return symbol; }
    public String getCompanyName()     { return companyName; }
    public double getCurrentPrice()    { return currentPrice; }
    public double getOpenPrice()       { return openPrice; }
    public double getHighPrice()       { return highPrice; }
    public double getLowPrice()        { return lowPrice; }
    public long   getVolume()          { return volume; }
    public double getChange()          { return change; }
    public double getChangePercent()   { return changePercent; }
    public String getSector()          { return sector; }
    public List<Double> getPriceHistory() { return new ArrayList<>(priceHistory); }

    // ── Package-level setter for price (used by market engine) ────────────────
    public void setCurrentPrice(double price) {
        this.currentPrice = Math.round(price * 100.0) / 100.0;
        priceHistory.add(this.currentPrice);
        if (priceHistory.size() > 50) priceHistory.remove(0);
    }

    @Override
    public String toString() {
        return String.format("%-6s | %-28s | $%8.2f | %+7.2f (%+6.2f%%) | Vol: %,d",
                symbol, companyName, currentPrice, change, changePercent, volume);
    }
}
