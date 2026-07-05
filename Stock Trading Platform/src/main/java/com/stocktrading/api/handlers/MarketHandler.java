package com.stocktrading.api.handlers;

import com.stocktrading.api.JsonUtil;
import com.stocktrading.api.SessionManager;
import com.stocktrading.model.Stock;
import com.stocktrading.service.MarketEngine;
import com.stocktrading.service.UserManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles all market data endpoints:
 * <ul>
 *   <li>GET /api/market          — all stocks (live prices)</li>
 *   <li>GET /api/market/stock    — single stock details + price history</li>
 *   <li>GET /api/market/movers   — top 5 gainers and top 5 losers</li>
 * </ul>
 */
public class MarketHandler extends BaseHandler {

    private final MarketEngine market;

    public MarketHandler(SessionManager sessionManager, UserManager userManager, MarketEngine market) {
        super(sessionManager, userManager);
        this.market = market;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { handleOptions(ex); return; }

        String path = ex.getRequestURI().getPath();

        if (path.endsWith("/movers"))                  handleMovers(ex);
        else if (path.contains("/stock"))              handleSingleStock(ex);
        else                                           handleAllStocks(ex);
    }

    // ── GET /api/market ───────────────────────────────────────────────────────

    private void handleAllStocks(HttpExchange ex) throws IOException {
        List<String> stockJsonList = new ArrayList<>();
        for (Stock s : market.getAllStocks().values()) {
            stockJsonList.add(stockToJson(s, false));
        }
        sendJson(ex, 200, JsonUtil.obj(
                JsonUtil.field("success", JsonUtil.bool(true)),
                JsonUtil.field("stocks",  JsonUtil.arr(stockJsonList))
        ));
    }

    // ── GET /api/market/stock?symbol=AAPL ────────────────────────────────────

    private void handleSingleStock(HttpExchange ex) throws IOException {
        String symbol = getQueryParam(ex, "symbol");
        if (symbol == null || symbol.isBlank()) {
            sendError(ex, 400, "Query parameter 'symbol' is required.");
            return;
        }

        Stock s = market.getStock(symbol.toUpperCase());
        if (s == null) {
            sendError(ex, 404, "Stock not found: " + symbol.toUpperCase());
            return;
        }

        sendJson(ex, 200, JsonUtil.obj(
                JsonUtil.field("success", JsonUtil.bool(true)),
                JsonUtil.field("stock",   stockToJson(s, true))          // include history
        ));
    }

    // ── GET /api/market/movers ────────────────────────────────────────────────

    private void handleMovers(HttpExchange ex) throws IOException {
        List<String> gainers = market.getTopGainers(5).stream()
                .map(s -> stockToJson(s, false)).collect(Collectors.toList());
        List<String> losers  = market.getTopLosers(5).stream()
                .map(s -> stockToJson(s, false)).collect(Collectors.toList());

        sendJson(ex, 200, JsonUtil.obj(
                JsonUtil.field("success", JsonUtil.bool(true)),
                JsonUtil.field("gainers", JsonUtil.arr(gainers)),
                JsonUtil.field("losers",  JsonUtil.arr(losers))
        ));
    }

    // ── JSON builder ──────────────────────────────────────────────────────────

    /**
     * Serializes a Stock to a JSON object.
     * @param includeHistory if true, adds the priceHistory array (used in detail view)
     */
    private String stockToJson(Stock s, boolean includeHistory) {
        List<String> fields = new ArrayList<>();
        fields.add(JsonUtil.field("symbol",        JsonUtil.str(s.getSymbol())));
        fields.add(JsonUtil.field("companyName",   JsonUtil.str(s.getCompanyName())));
        fields.add(JsonUtil.field("sector",        JsonUtil.str(s.getSector())));
        fields.add(JsonUtil.field("currentPrice",  JsonUtil.num(s.getCurrentPrice())));
        fields.add(JsonUtil.field("openPrice",     JsonUtil.num(s.getOpenPrice())));
        fields.add(JsonUtil.field("highPrice",     JsonUtil.num(s.getHighPrice())));
        fields.add(JsonUtil.field("lowPrice",      JsonUtil.num(s.getLowPrice())));
        fields.add(JsonUtil.field("change",        JsonUtil.num(s.getChange())));
        fields.add(JsonUtil.field("changePercent", JsonUtil.num(s.getChangePercent())));
        fields.add(JsonUtil.field("volume",        JsonUtil.num(s.getVolume())));

        if (includeHistory) {
            List<String> hist = s.getPriceHistory().stream()
                    .map(p -> String.format("%.2f", p))
                    .collect(Collectors.toList());
            fields.add(JsonUtil.field("priceHistory", JsonUtil.arr(hist)));
        }

        return JsonUtil.obj(fields.toArray(new String[0]));
    }
}
