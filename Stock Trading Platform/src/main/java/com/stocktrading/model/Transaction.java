package com.stocktrading.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a single buy or sell transaction.
 * Immutable after creation — ensures audit-trail integrity.
 */
public class Transaction implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Type { BUY, SELL }

    private final String transactionId;
    private final Type   type;
    private final String stockSymbol;
    private final String companyName;
    private final int    quantity;
    private final double pricePerShare;
    private final double totalAmount;
    private final LocalDateTime timestamp;
    private final double balanceAfter;

    private static int idCounter = 1000;

    public Transaction(Type type, String stockSymbol, String companyName,
                       int quantity, double pricePerShare, double balanceAfter) {
        this.transactionId  = "TXN-" + (++idCounter);
        this.type           = type;
        this.stockSymbol    = stockSymbol;
        this.companyName    = companyName;
        this.quantity       = quantity;
        this.pricePerShare  = pricePerShare;
        this.totalAmount    = quantity * pricePerShare;
        this.timestamp      = LocalDateTime.now();
        this.balanceAfter   = balanceAfter;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String        getTransactionId() { return transactionId; }
    public Type          getType()          { return type; }
    public String        getStockSymbol()   { return stockSymbol; }
    public String        getCompanyName()   { return companyName; }
    public int           getQuantity()      { return quantity; }
    public double        getPricePerShare() { return pricePerShare; }
    public double        getTotalAmount()   { return totalAmount; }
    public LocalDateTime getTimestamp()     { return timestamp; }
    public double        getBalanceAfter()  { return balanceAfter; }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return String.format("[%s] %s | %s | %-6s x%4d @ $%8.2f = $%10.2f | Bal: $%10.2f",
                timestamp.format(fmt), transactionId, type.name(),
                stockSymbol, quantity, pricePerShare, totalAmount, balanceAfter);
    }
}
