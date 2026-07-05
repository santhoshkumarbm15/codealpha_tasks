package com.stocktrading.service;

import com.stocktrading.model.Stock;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Market Engine – manages all listed stocks and drives real-time price simulation.
 * Uses a Timer to periodically update prices on a separate thread.
 */
public class MarketEngine {

    // All stocks listed on this simulated exchange
    private final Map<String, Stock> stocks = new LinkedHashMap<>();

    private Timer  priceUpdateTimer;
    private boolean marketOpen = false;

    // How often (ms) the prices refresh
    private static final long REFRESH_INTERVAL_MS = 3000;

    public MarketEngine() {
        initializeMarket();
    }

    /**
     * Seeds the market with a diverse set of realistic stocks.
     */
    private void initializeMarket() {
        // symbol, name, initialPrice, sector, volatility
        addStock(new Stock("AAPL",  "Apple Inc.",                  189.50, "Technology",    0.012));
        addStock(new Stock("MSFT",  "Microsoft Corporation",        415.20, "Technology",    0.010));
        addStock(new Stock("GOOGL", "Alphabet Inc.",                178.40, "Technology",    0.013));
        addStock(new Stock("AMZN",  "Amazon.com Inc.",              198.60, "Consumer",      0.014));
        addStock(new Stock("TSLA",  "Tesla Inc.",                   248.90, "Automotive",    0.025));
        addStock(new Stock("NVDA",  "NVIDIA Corporation",           875.30, "Semiconductors",0.022));
        addStock(new Stock("META",  "Meta Platforms Inc.",          500.10, "Technology",    0.016));
        addStock(new Stock("NFLX",  "Netflix Inc.",                 680.75, "Media",         0.018));
        addStock(new Stock("JPM",   "JPMorgan Chase & Co.",         210.30, "Finance",       0.009));
        addStock(new Stock("BAC",   "Bank of America Corp.",         39.80, "Finance",       0.011));
        addStock(new Stock("GS",    "Goldman Sachs Group Inc.",     475.60, "Finance",       0.013));
        addStock(new Stock("JNJ",   "Johnson & Johnson",            155.20, "Healthcare",    0.007));
        addStock(new Stock("PFE",   "Pfizer Inc.",                   28.90, "Healthcare",    0.009));
        addStock(new Stock("XOM",   "Exxon Mobil Corporation",       115.40, "Energy",       0.011));
        addStock(new Stock("CVX",   "Chevron Corporation",           153.70, "Energy",       0.010));
        addStock(new Stock("WMT",   "Walmart Inc.",                  185.30, "Retail",       0.007));
        addStock(new Stock("KO",    "The Coca-Cola Company",          62.80, "Beverages",    0.006));
        addStock(new Stock("DIS",   "The Walt Disney Company",        97.45, "Entertainment",0.014));
        addStock(new Stock("UBER",  "Uber Technologies Inc.",         79.60, "Transport",    0.020));
        addStock(new Stock("SPOT",  "Spotify Technology S.A.",       305.40, "Media",        0.019));
    }

    private void addStock(Stock s) {
        stocks.put(s.getSymbol(), s);
    }

    // ── Market Control ────────────────────────────────────────────────────────

    /**
     * Opens the market and begins live price simulation.
     */
    public void openMarket() {
        if (marketOpen) return;
        marketOpen = true;
        priceUpdateTimer = new Timer("MarketPriceEngine", true);
        priceUpdateTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                stocks.values().forEach(Stock::simulatePriceChange);
            }
        }, 0, REFRESH_INTERVAL_MS);
        System.out.println("  Market is now OPEN. Prices update every " +
                (REFRESH_INTERVAL_MS / 1000) + " seconds.");
    }

    /**
     * Closes the market and stops price simulation.
     */
    public void closeMarket() {
        if (!marketOpen) return;
        priceUpdateTimer.cancel();
        marketOpen = false;
        System.out.println("  Market CLOSED.");
    }

    // ── Data Access ───────────────────────────────────────────────────────────

    public Stock getStock(String symbol) {
        return stocks.get(symbol.toUpperCase());
    }

    public Map<String, Stock> getAllStocks() {
        return Collections.unmodifiableMap(stocks);
    }

    public boolean isMarketOpen() { return marketOpen; }

    /**
     * Returns top gainers (positive change) sorted descending.
     */
    public java.util.List<Stock> getTopGainers(int limit) {
        return stocks.values().stream()
                .filter(s -> s.getChangePercent() > 0)
                .sorted((a, b) -> Double.compare(b.getChangePercent(), a.getChangePercent()))
                .limit(limit)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Returns top losers (negative change) sorted ascending.
     */
    public java.util.List<Stock> getTopLosers(int limit) {
        return stocks.values().stream()
                .filter(s -> s.getChangePercent() < 0)
                .sorted((a, b) -> Double.compare(a.getChangePercent(), b.getChangePercent()))
                .limit(limit)
                .collect(java.util.stream.Collectors.toList());
    }
}
