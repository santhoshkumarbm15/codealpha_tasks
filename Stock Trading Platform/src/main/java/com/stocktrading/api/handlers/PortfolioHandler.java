package com.stocktrading.api.handlers;

import com.stocktrading.api.JsonUtil;
import com.stocktrading.api.SessionManager;
import com.stocktrading.model.PortfolioHolding;
import com.stocktrading.model.Stock;
import com.stocktrading.model.Transaction;
import com.stocktrading.model.User;
import com.stocktrading.service.MarketEngine;
import com.stocktrading.service.UserManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles user portfolio, transaction history, and performance analytics endpoints.
 * This single handler is registered on three contexts:
 * <ul>
 *   <li>GET /api/portfolio    — holdings with live P&amp;L</li>
 *   <li>GET /api/transactions — complete trade history (newest first)</li>
 *   <li>GET /api/performance  — account performance summary</li>
 * </ul>
 */
public class PortfolioHandler extends BaseHandler {

    private final MarketEngine market;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public PortfolioHandler(SessionManager sessionManager, UserManager userManager, MarketEngine market) {
        super(sessionManager, userManager);
        this.market = market;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { handleOptions(ex); return; }

        User user = getAuthenticatedUser(ex);
        if (user == null) { sendError(ex, 401, "Authentication required."); return; }

        String path = ex.getRequestURI().getPath();

        if      (path.endsWith("/portfolio"))    handlePortfolio(ex, user);
        else if (path.endsWith("/transactions")) handleTransactions(ex, user);
        else if (path.endsWith("/performance"))  handlePerformance(ex, user);
        else handlePortfolio(ex, user);  // default
    }

    // ── GET /api/portfolio ────────────────────────────────────────────────────

    private void handlePortfolio(HttpExchange ex, User user) throws IOException {
        List<String> holdingList = new ArrayList<>();

        for (PortfolioHolding h : user.getPortfolio().values()) {
            Stock s = market.getStock(h.getStockSymbol());
            if (s == null) continue;

            double mktVal        = h.getMarketValue(s.getCurrentPrice());
            double unrealizedPnL = h.getUnrealizedPnL(s.getCurrentPrice());
            double pnlPercent    = h.getAverageCostBasis() > 0
                    ? ((s.getCurrentPrice() - h.getAverageCostBasis()) / h.getAverageCostBasis()) * 100.0
                    : 0.0;

            holdingList.add(JsonUtil.obj(
                    JsonUtil.field("symbol",        JsonUtil.str(h.getStockSymbol())),
                    JsonUtil.field("companyName",   JsonUtil.str(h.getCompanyName())),
                    JsonUtil.field("sector",        JsonUtil.str(s.getSector())),
                    JsonUtil.field("quantity",      JsonUtil.num(h.getQuantity())),
                    JsonUtil.field("avgCost",       JsonUtil.num(h.getAverageCostBasis())),
                    JsonUtil.field("currentPrice",  JsonUtil.num(s.getCurrentPrice())),
                    JsonUtil.field("marketValue",   JsonUtil.num(mktVal)),
                    JsonUtil.field("totalInvested", JsonUtil.num(h.getTotalInvested())),
                    JsonUtil.field("unrealizedPnL", JsonUtil.num(unrealizedPnL)),
                    JsonUtil.field("realizedPnL",   JsonUtil.num(h.getRealizedPnL())),
                    JsonUtil.field("pnlPercent",    JsonUtil.num(pnlPercent)),
                    JsonUtil.field("changePercent", JsonUtil.num(s.getChangePercent()))
            ));
        }

        double totalEquity   = user.getTotalPortfolioValue(market.getAllStocks());
        double netWorth      = user.getNetWorth(market.getAllStocks());
        double overallPnL    = user.getOverallPnL(market.getAllStocks());
        double unrealizedPnL = user.getTotalUnrealizedPnL(market.getAllStocks());

        sendJson(ex, 200, JsonUtil.obj(
                JsonUtil.field("success",       JsonUtil.bool(true)),
                JsonUtil.field("holdings",      JsonUtil.arr(holdingList)),
                JsonUtil.field("cashBalance",   JsonUtil.num(user.getCashBalance())),
                JsonUtil.field("totalEquity",   JsonUtil.num(totalEquity)),
                JsonUtil.field("netWorth",      JsonUtil.num(netWorth)),
                JsonUtil.field("overallPnL",    JsonUtil.num(overallPnL)),
                JsonUtil.field("unrealizedPnL", JsonUtil.num(unrealizedPnL))
        ));
    }

    // ── GET /api/transactions ─────────────────────────────────────────────────

    private void handleTransactions(HttpExchange ex, User user) throws IOException {
        List<Transaction> txns    = user.getTransactionHistory();
        List<String>      txnList = new ArrayList<>();

        // Newest first
        for (int i = txns.size() - 1; i >= 0; i--) {
            Transaction t = txns.get(i);
            txnList.add(JsonUtil.obj(
                    JsonUtil.field("id",           JsonUtil.str(t.getTransactionId())),
                    JsonUtil.field("type",         JsonUtil.str(t.getType().name())),
                    JsonUtil.field("symbol",       JsonUtil.str(t.getStockSymbol())),
                    JsonUtil.field("company",      JsonUtil.str(t.getCompanyName())),
                    JsonUtil.field("quantity",     JsonUtil.num(t.getQuantity())),
                    JsonUtil.field("price",        JsonUtil.num(t.getPricePerShare())),
                    JsonUtil.field("total",        JsonUtil.num(t.getTotalAmount())),
                    JsonUtil.field("balanceAfter", JsonUtil.num(t.getBalanceAfter())),
                    JsonUtil.field("timestamp",    JsonUtil.str(t.getTimestamp().format(FMT)))
            ));
        }

        sendJson(ex, 200, JsonUtil.obj(
                JsonUtil.field("success",      JsonUtil.bool(true)),
                JsonUtil.field("transactions", JsonUtil.arr(txnList)),
                JsonUtil.field("total",        JsonUtil.num(txns.size()))
        ));
    }

    // ── GET /api/performance ──────────────────────────────────────────────────

    private void handlePerformance(HttpExchange ex, User user) throws IOException {
        double netWorth      = user.getNetWorth(market.getAllStocks());
        double overallPnL    = user.getOverallPnL(market.getAllStocks());
        double unrealizedPnL = user.getTotalUnrealizedPnL(market.getAllStocks());
        double realizedPnL   = user.getTotalRealizedPnL();
        double returnPct     = user.getInitialDeposit() > 0
                ? (overallPnL / user.getInitialDeposit()) * 100.0 : 0.0;

        List<Transaction> txns = user.getTransactionHistory();
        long buyCount  = txns.stream().filter(t -> t.getType() == Transaction.Type.BUY).count();
        long sellCount = txns.stream().filter(t -> t.getType() == Transaction.Type.SELL).count();

        sendJson(ex, 200, JsonUtil.obj(
                JsonUtil.field("success",        JsonUtil.bool(true)),
                JsonUtil.field("initialDeposit", JsonUtil.num(user.getInitialDeposit())),
                JsonUtil.field("cashBalance",    JsonUtil.num(user.getCashBalance())),
                JsonUtil.field("totalEquity",    JsonUtil.num(user.getTotalPortfolioValue(market.getAllStocks()))),
                JsonUtil.field("netWorth",       JsonUtil.num(netWorth)),
                JsonUtil.field("overallPnL",     JsonUtil.num(overallPnL)),
                JsonUtil.field("returnPercent",  JsonUtil.num(returnPct)),
                JsonUtil.field("unrealizedPnL",  JsonUtil.num(unrealizedPnL)),
                JsonUtil.field("realizedPnL",    JsonUtil.num(realizedPnL)),
                JsonUtil.field("totalTrades",    JsonUtil.num(txns.size())),
                JsonUtil.field("buyTrades",      JsonUtil.num((int) buyCount)),
                JsonUtil.field("sellTrades",     JsonUtil.num((int) sellCount))
        ));
    }
}
