# StockTrade Pro 📈
## A Java Console-Based Stock Trading Platform

> **College Certificate Project** — CodeAlpha Internship Task 2

---

## 🎯 Features

| Feature | Description |
|---|---|
| 📊 Market Overview | Live display of 20 stocks across 10 sectors |
| 💹 Real-time Simulation | Prices update every 3 seconds via background thread |
| 🛒 Buy / Sell | Full buy/sell operations with trade confirmation |
| 💼 Portfolio Tracking | Weighted avg cost, unrealized & realized P&L |
| 📜 Transaction History | Complete audit trail of all trades |
| 📈 Performance Report | Net worth, ROI, total P&L dashboard |
| 🏆 Top Movers | Top 5 gainers and losers |
| 💾 Data Persistence | User data saved to `data/users.dat` (File I/O) |
| 🔐 Authentication | User registration and login with hashed passwords |
| 📉 Sparkline Charts | ASCII price trend charts in stock detail view |

---

## 🏗️ Project Structure

```
Stock Trading Platform/
├── src/main/java/com/stocktrading/
│   ├── Main.java                        ← Entry point
│   ├── model/
│   │   ├── Stock.java                   ← Stock entity + price simulation
│   │   ├── Transaction.java             ← Immutable trade record
│   │   ├── PortfolioHolding.java        ← Holding with cost basis + P&L
│   │   └── User.java                    ← User account + trading operations
│   ├── service/
│   │   ├── MarketEngine.java            ← 20-stock market + Timer-based simulation
│   │   ├── UserManager.java             ← Auth + File I/O persistence
│   │   └── TradingService.java          ← Business logic + commission fees
│   └── ui/
│       └── ConsoleUI.java               ← ANSI color console interface
├── data/
│   └── users.dat                        ← Serialized user data (auto-created)
├── out/                                 ← Compiled .class files
├── run.bat                              ← One-click build & run (Windows)
└── README.md
```

---

## 🚀 How to Run

### Prerequisites
- Java JDK 11 or higher installed
- `java` and `javac` available in PATH

### Option 1: Double-click
```
Double-click run.bat
```

### Option 2: Command line
```bash
# From the project root:
javac -d out -sourcepath src\main\java src\main\java\com\stocktrading\model\Stock.java src\main\java\com\stocktrading\model\Transaction.java src\main\java\com\stocktrading\model\PortfolioHolding.java src\main\java\com\stocktrading\model\User.java src\main\java\com\stocktrading\service\MarketEngine.java src\main\java\com\stocktrading\service\UserManager.java src\main\java\com\stocktrading\service\TradingService.java src\main\java\com\stocktrading\ui\ConsoleUI.java src\main\java\com\stocktrading\Main.java

java -cp out com.stocktrading.Main
```

---

## 🎮 Usage Guide

1. **Register** a new account with a starting deposit (min $100)
2. **Login** with your credentials
3. **View Market** to see all 20 stocks and live prices
4. **Search Stock** to see detailed info + sparkline chart
5. **Buy / Sell** stocks with quantity confirmation
6. **Portfolio** shows real-time P&L for all holdings
7. **Transaction History** shows your last 20 trades
8. **Performance Summary** shows overall ROI and account stats

---

## 🧱 OOP Design Principles Used

| Principle | Where Applied |
|---|---|
| **Encapsulation** | All model classes have private fields + getters |
| **Abstraction** | `TradingService` abstracts buy/sell logic from UI |
| **Immutability** | `Transaction` is effectively immutable after creation |
| **Separation of Concerns** | Model / Service / UI layers are independent |
| **Dependency Injection** | `Main.java` wires services together |
| **Collections Framework** | `HashMap`, `ArrayList`, `LinkedHashMap` used throughout |
| **Serialization** | `Serializable` interface on all model classes for File I/O |

---

## 📦 Stocks Available (20 Stocks, 10 Sectors)

| Symbol | Company | Sector |
|---|---|---|
| AAPL | Apple Inc. | Technology |
| MSFT | Microsoft Corporation | Technology |
| GOOGL | Alphabet Inc. | Technology |
| NVDA | NVIDIA Corporation | Semiconductors |
| TSLA | Tesla Inc. | Automotive |
| AMZN | Amazon.com Inc. | Consumer |
| META | Meta Platforms | Technology |
| NFLX | Netflix Inc. | Media |
| SPOT | Spotify | Media |
| JPM | JPMorgan Chase | Finance |
| BAC | Bank of America | Finance |
| GS | Goldman Sachs | Finance |
| JNJ | Johnson & Johnson | Healthcare |
| PFE | Pfizer Inc. | Healthcare |
| XOM | Exxon Mobil | Energy |
| CVX | Chevron Corp | Energy |
| WMT | Walmart Inc. | Retail |
| KO | Coca-Cola Company | Beverages |
| DIS | Walt Disney Company | Entertainment |
| UBER | Uber Technologies | Transport |

---

*Built with Java — CodeAlpha Internship Project*
