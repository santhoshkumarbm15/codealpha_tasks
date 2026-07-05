package com.stocktrading.ui;

import com.stocktrading.model.PortfolioHolding;
import com.stocktrading.model.Stock;
import com.stocktrading.model.Transaction;
import com.stocktrading.model.User;
import com.stocktrading.service.MarketEngine;
import com.stocktrading.service.TradingService;
import com.stocktrading.service.UserManager;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Console UI – the main interactive shell for the Stock Trading Platform.
 * Provides a menu-driven interface for all platform features.
 */
public class ConsoleUI {

    // ── ANSI color codes for a rich console experience ────────────────────────
    private static final String RESET   = "\u001B[0m";
    private static final String BOLD    = "\u001B[1m";
    private static final String RED     = "\u001B[31m";
    private static final String GREEN   = "\u001B[32m";
    private static final String YELLOW  = "\u001B[33m";
    private static final String BLUE    = "\u001B[34m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String CYAN    = "\u001B[36m";
    private static final String WHITE   = "\u001B[37m";
    private static final String BG_DARK = "\u001B[40m";

    private final MarketEngine  market;
    private final UserManager   userMgr;
    private final TradingService tradeSvc;
    private final Scanner        sc;

    public ConsoleUI(MarketEngine market, UserManager userMgr, TradingService tradeSvc) {
        this.market   = market;
        this.userMgr  = userMgr;
        this.tradeSvc = tradeSvc;
        this.sc       = new Scanner(System.in);
    }

    // ── Entry Point ───────────────────────────────────────────────────────────

    public void start() {
        printBanner();
        market.openMarket();

        boolean running = true;
        while (running) {
            if (!userMgr.isLoggedIn()) {
                running = authMenu();
            } else {
                running = mainMenu();
            }
        }

        market.closeMarket();
        userMgr.saveUsers();
        println(CYAN + "\n  Thank you for using StockTrade Pro. Goodbye!\n" + RESET);
    }

    // ── Authentication Menu ───────────────────────────────────────────────────

    private boolean authMenu() {
        printSectionHeader("WELCOME — PLEASE LOG IN OR REGISTER");
        println("  " + CYAN + "1." + RESET + " Login");
        println("  " + CYAN + "2." + RESET + " Register New Account");
        println("  " + CYAN + "3." + RESET + " Exit");
        print("\n  Enter choice: ");

        String choice = sc.nextLine().trim();
        switch (choice) {
            case "1" -> doLogin();
            case "2" -> doRegister();
            case "3" -> { return false; }
            default  -> printError("Invalid option. Please enter 1, 2, or 3.");
        }
        return true;
    }

    private void doLogin() {
        println("\n  " + BOLD + "── LOGIN ──" + RESET);
        print("  Username : ");
        String username = sc.nextLine().trim();
        print("  Password : ");
        String password = sc.nextLine().trim();

        try {
            User u = userMgr.login(username, password);
            printSuccess("Welcome back, " + u.getUsername() + "! Cash balance: $" +
                         fmt(u.getCashBalance()));
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

    private void doRegister() {
        println("\n  " + BOLD + "── CREATE ACCOUNT ──" + RESET);
        print("  Username         : ");
        String username = sc.nextLine().trim();
        print("  Password (min 4) : ");
        String password = sc.nextLine().trim();
        print("  Initial Deposit  : $");
        String depositStr = sc.nextLine().trim();

        try {
            double deposit = Double.parseDouble(depositStr);
            User u = userMgr.register(username, password, deposit);
            printSuccess("Account created! Welcome, " + u.getUsername() +
                         ". Starting balance: $" + fmt(u.getCashBalance()));
        } catch (NumberFormatException e) {
            printError("Invalid deposit amount. Please enter a number.");
        } catch (IllegalArgumentException e) {
            printError(e.getMessage());
        }
    }

    // ── Main Menu ─────────────────────────────────────────────────────────────

    private boolean mainMenu() {
        User user = userMgr.getLoggedInUser();
        println("\n" + BOLD + CYAN + "  ╔══════════════════════════════════════╗" + RESET);
        println(  BOLD + CYAN + "  ║   StockTrade Pro — " + padRight(user.getUsername(), 16) + "  ║" + RESET);
        println(  BOLD + CYAN + "  ╚══════════════════════════════════════╝" + RESET);
        println("  Cash: " + YELLOW + "$" + fmt(user.getCashBalance()) + RESET +
                "  |  Net Worth: " + GREEN + "$" + fmt(user.getNetWorth(market.getAllStocks())) + RESET);

        println("\n  " + CYAN + "1." + RESET + " Market Overview");
        println("  " + CYAN + "2." + RESET + " Search / View Stock Details");
        println("  " + CYAN + "3." + RESET + " Buy Stock");
        println("  " + CYAN + "4." + RESET + " Sell Stock");
        println("  " + CYAN + "5." + RESET + " My Portfolio");
        println("  " + CYAN + "6." + RESET + " Transaction History");
        println("  " + CYAN + "7." + RESET + " Performance Summary");
        println("  " + CYAN + "8." + RESET + " Top Gainers & Losers");
        println("  " + CYAN + "9." + RESET + " Logout");
        println("  " + CYAN + "0." + RESET + " Exit");
        print("\n  Enter choice: ");

        String choice = sc.nextLine().trim();
        switch (choice) {
            case "1" -> showMarketOverview();
            case "2" -> showStockDetails();
            case "3" -> doBuyStock();
            case "4" -> doSellStock();
            case "5" -> showPortfolio();
            case "6" -> showTransactionHistory();
            case "7" -> showPerformanceSummary();
            case "8" -> showGainersLosers();
            case "9" -> { userMgr.logout(); printSuccess("Logged out successfully."); }
            case "0" -> { return false; }
            default  -> printError("Invalid option. Please choose 0–9.");
        }
        return true;
    }

    // ── Market Overview ───────────────────────────────────────────────────────

    private void showMarketOverview() {
        printSectionHeader("LIVE MARKET DATA — " + market.getAllStocks().size() + " STOCKS");
        println("  " + padRight("Symbol", 7) + " " +
                padRight("Company", 29) + " " +
                padLeft("Price", 9) + " " +
                padLeft("Change", 14) + " " +
                padLeft("Volume", 14));
        println("  " + "─".repeat(80));

        for (Stock s : market.getAllStocks().values()) {
            String changeStr = String.format("%+.2f (%+.2f%%)", s.getChange(), s.getChangePercent());
            String color     = s.getChangePercent() >= 0 ? GREEN : RED;
            println("  " + YELLOW + padRight(s.getSymbol(), 7) + RESET +
                    padRight(s.getCompanyName(), 29) + " " +
                    WHITE + padLeft("$" + fmt(s.getCurrentPrice()), 9) + RESET + "  " +
                    color + padLeft(changeStr, 20) + RESET + "  " +
                    padLeft(String.format("%,d", s.getVolume()), 12));
        }
        println("  " + "─".repeat(80));
    }

    // ── Stock Details ─────────────────────────────────────────────────────────

    private void showStockDetails() {
        print("  Enter stock symbol: ");
        String sym = sc.nextLine().trim().toUpperCase();
        Stock s = market.getStock(sym);
        if (s == null) { printError("Symbol '" + sym + "' not found."); return; }

        printSectionHeader("STOCK DETAILS — " + s.getSymbol());
        println("  Company    : " + BOLD + s.getCompanyName() + RESET);
        println("  Sector     : " + s.getSector());
        println("  Price      : " + YELLOW + "$" + fmt(s.getCurrentPrice()) + RESET);
        println("  Open       : $" + fmt(s.getOpenPrice()));
        println("  High       : " + GREEN + "$" + fmt(s.getHighPrice()) + RESET);
        println("  Low        : " + RED   + "$" + fmt(s.getLowPrice())  + RESET);
        String pct = s.getChangePercent() >= 0 ? GREEN : RED;
        println("  Change     : " + pct + String.format("%+.2f (%+.2f%%)", s.getChange(), s.getChangePercent()) + RESET);
        println("  Volume     : " + String.format("%,d", s.getVolume()));

        // Mini sparkline from price history
        List<Double> hist = s.getPriceHistory();
        if (hist.size() > 1) {
            println("\n  Price Trend (last " + hist.size() + " ticks):");
            println("  " + buildSparkline(hist));
        }
    }

    // ── Buy ───────────────────────────────────────────────────────────────────

    private void doBuyStock() {
        printSectionHeader("BUY STOCK");
        print("  Stock symbol  : ");
        String sym = sc.nextLine().trim().toUpperCase();
        Stock s = market.getStock(sym);
        if (s == null) { printError("Symbol not found."); return; }

        println("  Current price : " + YELLOW + "$" + fmt(s.getCurrentPrice()) + RESET);
        println("  Your balance  : $" + fmt(userMgr.getLoggedInUser().getCashBalance()));
        print("  Quantity      : ");
        String qtyStr = sc.nextLine().trim();

        try {
            int qty = Integer.parseInt(qtyStr);
            double estimatedCost = s.getCurrentPrice() * qty;
            println(String.format("  Estimated cost: $%.2f (+ ~$%.2f commission)", estimatedCost, estimatedCost * 0.001));
            print("  Confirm purchase? (y/n): ");
            if (!sc.nextLine().trim().equalsIgnoreCase("y")) {
                println("  Trade cancelled.");
                return;
            }
            Transaction txn = tradeSvc.executeBuy(sym, qty);
            printSuccess("BUY order executed!");
            println("  " + txn);
        } catch (NumberFormatException e) {
            printError("Invalid quantity.");
        } catch (Exception e) {
            printError(e.getMessage());
        }
    }

    // ── Sell ──────────────────────────────────────────────────────────────────

    private void doSellStock() {
        printSectionHeader("SELL STOCK");
        User user = userMgr.getLoggedInUser();
        if (user.getPortfolio().isEmpty()) {
            printError("Your portfolio is empty. Buy stocks first.");
            return;
        }

        println("  Your Holdings:");
        for (PortfolioHolding h : user.getPortfolio().values()) {
            Stock s = market.getStock(h.getStockSymbol());
            double mktVal = s != null ? h.getMarketValue(s.getCurrentPrice()) : 0;
            println("  " + YELLOW + h.getStockSymbol() + RESET +
                    " | Qty: " + h.getQuantity() +
                    " | Avg Cost: $" + fmt(h.getAverageCostBasis()) +
                    " | Market Val: $" + fmt(mktVal));
        }

        print("\n  Stock symbol  : ");
        String sym = sc.nextLine().trim().toUpperCase();
        Stock s = market.getStock(sym);
        if (s == null) { printError("Symbol not found."); return; }

        println("  Current price : " + YELLOW + "$" + fmt(s.getCurrentPrice()) + RESET);
        print("  Quantity      : ");
        String qtyStr = sc.nextLine().trim();

        try {
            int qty = Integer.parseInt(qtyStr);
            double estimatedRevenue = s.getCurrentPrice() * qty;
            println(String.format("  Estimated revenue: $%.2f", estimatedRevenue));
            print("  Confirm sale? (y/n): ");
            if (!sc.nextLine().trim().equalsIgnoreCase("y")) {
                println("  Trade cancelled.");
                return;
            }
            Transaction txn = tradeSvc.executeSell(sym, qty);
            printSuccess("SELL order executed!");
            println("  " + txn);
        } catch (NumberFormatException e) {
            printError("Invalid quantity.");
        } catch (Exception e) {
            printError(e.getMessage());
        }
    }

    // ── Portfolio ─────────────────────────────────────────────────────────────

    private void showPortfolio() {
        User user = userMgr.getLoggedInUser();
        printSectionHeader("MY PORTFOLIO — " + user.getUsername());

        if (user.getPortfolio().isEmpty()) {
            println("  Portfolio is empty. Start trading to build your portfolio!");
            return;
        }

        println("  " + padRight("Symbol", 7) +
                padRight("Company", 28) +
                padLeft("Qty", 6) +
                padLeft("Avg Cost", 11) +
                padLeft("Curr Price", 11) +
                padLeft("Mkt Value", 12) +
                padLeft("P&L", 12));
        println("  " + "─".repeat(88));

        double totalValue = 0, totalPnL = 0;
        for (PortfolioHolding h : user.getPortfolio().values()) {
            Stock s = market.getStock(h.getStockSymbol());
            if (s == null) continue;
            double mktVal    = h.getMarketValue(s.getCurrentPrice());
            double pnl       = h.getUnrealizedPnL(s.getCurrentPrice());
            String pnlColor  = pnl >= 0 ? GREEN : RED;
            totalValue += mktVal;
            totalPnL   += pnl;

            println("  " + YELLOW + padRight(h.getStockSymbol(), 7) + RESET +
                    padRight(h.getCompanyName(), 28) +
                    padLeft(String.valueOf(h.getQuantity()), 6) +
                    padLeft("$" + fmt(h.getAverageCostBasis()), 11) +
                    padLeft("$" + fmt(s.getCurrentPrice()), 11) +
                    padLeft("$" + fmt(mktVal), 12) +
                    pnlColor + padLeft((pnl >= 0 ? "+" : "") + "$" + fmt(pnl), 12) + RESET);
        }

        println("  " + "─".repeat(88));
        String totPnLColor = totalPnL >= 0 ? GREEN : RED;
        println("  " + BOLD +
                padRight("TOTAL EQUITY", 53) +
                padLeft("$" + fmt(totalValue), 12) +
                totPnLColor + padLeft((totalPnL >= 0 ? "+" : "") + "$" + fmt(totalPnL), 12) + RESET);
        println("\n  Cash Balance : $" + fmt(user.getCashBalance()));
        println("  Net Worth    : " + BOLD + "$" + fmt(user.getNetWorth(market.getAllStocks())) + RESET);
    }

    // ── Transaction History ───────────────────────────────────────────────────

    private void showTransactionHistory() {
        User user = userMgr.getLoggedInUser();
        printSectionHeader("TRANSACTION HISTORY — " + user.getUsername());
        List<Transaction> history = user.getTransactionHistory();

        if (history.isEmpty()) {
            println("  No transactions yet.");
            return;
        }

        // Show last 20 transactions, newest first
        int start = Math.max(0, history.size() - 20);
        for (int i = history.size() - 1; i >= start; i--) {
            Transaction t = history.get(i);
            String color = t.getType() == Transaction.Type.BUY ? GREEN : RED;
            println("  " + color + t.getType().name() + RESET + " | " + t);
        }
        println("\n  Total transactions: " + history.size());
    }

    // ── Performance Summary ───────────────────────────────────────────────────

    private void showPerformanceSummary() {
        User user = userMgr.getLoggedInUser();
        Map<String, Stock> allStocks = market.getAllStocks();
        printSectionHeader("PERFORMANCE SUMMARY — " + user.getUsername());

        double netWorth       = user.getNetWorth(allStocks);
        double overallPnL     = user.getOverallPnL(allStocks);
        double unrealizedPnL  = user.getTotalUnrealizedPnL(allStocks);
        double portfolioValue = user.getTotalPortfolioValue(allStocks);
        double returnPct      = (overallPnL / user.getInitialDeposit()) * 100;

        println("  ┌─────────────────────────────────────────┐");
        println("  │        ACCOUNT PERFORMANCE REPORT        │");
        println("  ├─────────────────────────────────────────┤");
        println("  │  Initial Deposit    : " + padLeft("$" + fmt(user.getInitialDeposit()), 16) + "   │");
        println("  │  Current Cash       : " + padLeft("$" + fmt(user.getCashBalance()), 16) + "   │");
        println("  │  Portfolio Equity   : " + padLeft("$" + fmt(portfolioValue), 16) + "   │");
        println("  │  Net Worth          : " + BOLD + padLeft("$" + fmt(netWorth), 16) + RESET + "   │");
        println("  ├─────────────────────────────────────────┤");
        String pnlColor  = overallPnL >= 0 ? GREEN : RED;
        String pnlStr    = (overallPnL >= 0 ? "+" : "") + "$" + fmt(Math.abs(overallPnL));
        String retStr    = String.format("%+.2f%%", returnPct);
        println("  │  Overall P&L        : " + pnlColor + padLeft(pnlStr, 16) + RESET + "   │");
        println("  │  Return on Capital  : " + pnlColor + padLeft(retStr, 16) + RESET + "   │");
        println("  │  Unrealized P&L     : " + pnlColor + padLeft(String.format("%+$.2f", unrealizedPnL), 16) + RESET + "   │");
        println("  │  Transactions Made  : " + padLeft(String.valueOf(user.getTransactionHistory().size()), 16) + "   │");
        println("  └─────────────────────────────────────────┘");
    }

    // ── Top Gainers & Losers ──────────────────────────────────────────────────

    private void showGainersLosers() {
        printSectionHeader("TOP MARKET MOVERS");
        List<Stock> gainers = market.getTopGainers(5);
        List<Stock> losers  = market.getTopLosers(5);

        println("  " + GREEN + BOLD + "▲ TOP 5 GAINERS" + RESET);
        if (gainers.isEmpty()) println("  No gainers yet.");
        for (int i = 0; i < gainers.size(); i++) {
            Stock s = gainers.get(i);
            println(String.format("  %d. " + YELLOW + "%-6s" + RESET + " $%-8.2f  " + GREEN + "%+.2f%%" + RESET,
                    i + 1, s.getSymbol(), s.getCurrentPrice(), s.getChangePercent()));
        }

        println("\n  " + RED + BOLD + "▼ TOP 5 LOSERS" + RESET);
        if (losers.isEmpty()) println("  No losers yet.");
        for (int i = 0; i < losers.size(); i++) {
            Stock s = losers.get(i);
            println(String.format("  %d. " + YELLOW + "%-6s" + RESET + " $%-8.2f  " + RED + "%+.2f%%"  + RESET,
                    i + 1, s.getSymbol(), s.getCurrentPrice(), s.getChangePercent()));
        }
    }

    // ── Sparkline Utility ─────────────────────────────────────────────────────

    private String buildSparkline(List<Double> prices) {
        String[] blocks = {"▁", "▂", "▃", "▄", "▅", "▆", "▇", "█"};
        double min = prices.stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double max = prices.stream().mapToDouble(Double::doubleValue).max().orElse(1);
        double range = max - min;
        if (range == 0) return "─".repeat(prices.size());

        StringBuilder sb = new StringBuilder();
        for (Double p : prices) {
            int idx = (int) Math.round(((p - min) / range) * (blocks.length - 1));
            idx = Math.max(0, Math.min(blocks.length - 1, idx));
            sb.append(blocks[idx]);
        }
        return CYAN + sb + RESET + String.format("  Min: $%.2f  Max: $%.2f", min, max);
    }

    // ── Print Helpers ─────────────────────────────────────────────────────────

    private void printBanner() {
        println(BOLD + CYAN);
        println("  ╔══════════════════════════════════════════════════════════╗");
        println("  ║        ██████ ████████  ██████   ██████  ██   ██        ║");
        println("  ║       ██         ██    ██    ██ ██       ██  ██         ║");
        println("  ║        ██████    ██    ██    ██ ██       █████          ║");
        println("  ║             ██   ██    ██    ██ ██       ██  ██         ║");
        println("  ║        ██████    ██     ██████   ██████  ██   ██        ║");
        println("  ╠══════════════════════════════════════════════════════════╣");
        println("  ║         S T O C K   T R A D E   P R O  v1.0            ║");
        println("  ║        Simulated Market Trading Platform                ║");
        println("  ╚══════════════════════════════════════════════════════════╝" + RESET);
        println("  20 Stocks  |  Real-time Simulation  |  Portfolio Tracking");
        println("  " + "─".repeat(62));
    }

    private void printSectionHeader(String title) {
        println("\n" + BOLD + BLUE + "  ┌─ " + title + " " + "─".repeat(Math.max(0, 54 - title.length())) + "┐" + RESET);
    }

    private void printSuccess(String msg) {
        println(GREEN + "\n  ✔  " + msg + RESET);
    }

    private void printError(String msg) {
        println(RED + "\n  ✘  ERROR: " + msg + RESET);
    }

    private void println(String s) { System.out.println(s); }
    private void print(String s)   { System.out.print(s); System.out.flush(); }

    private static String padRight(String s, int n) {
        return String.format("%-" + n + "s", s);
    }

    private static String padLeft(String s, int n) {
        return String.format("%" + n + "s", s);
    }

    private static String fmt(double d) {
        return String.format("%,.2f", d);
    }
}
