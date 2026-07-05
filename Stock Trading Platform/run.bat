@echo off
setlocal
echo.
echo  ============================================================
echo   StockTrade Pro — Web GUI Edition
echo   Backend: Java HTTP Server  ^|  Frontend: HTML/CSS/JS
echo  ============================================================
echo.

REM ── Create output directory ───────────────────────────────────
if not exist out mkdir out

REM ── Find all Java source files ────────────────────────────────
echo  [1/2] Compiling Java sources...
echo.

javac -d out ^
  src\main\java\com\stocktrading\model\Stock.java ^
  src\main\java\com\stocktrading\model\Transaction.java ^
  src\main\java\com\stocktrading\model\PortfolioHolding.java ^
  src\main\java\com\stocktrading\model\User.java ^
  src\main\java\com\stocktrading\service\MarketEngine.java ^
  src\main\java\com\stocktrading\service\UserManager.java ^
  src\main\java\com\stocktrading\service\TradingService.java ^
  src\main\java\com\stocktrading\api\JsonUtil.java ^
  src\main\java\com\stocktrading\api\SessionManager.java ^
  src\main\java\com\stocktrading\api\handlers\BaseHandler.java ^
  src\main\java\com\stocktrading\api\handlers\StaticFileHandler.java ^
  src\main\java\com\stocktrading\api\handlers\AuthHandler.java ^
  src\main\java\com\stocktrading\api\handlers\MarketHandler.java ^
  src\main\java\com\stocktrading\api\handlers\TradeHandler.java ^
  src\main\java\com\stocktrading\api\handlers\PortfolioHandler.java ^
  src\main\java\com\stocktrading\api\StockServer.java ^
  src\main\java\com\stocktrading\Main.java

if %errorlevel% neq 0 (
  echo.
  echo  [ERROR] Compilation failed. Check Java is installed ^(java -version^).
  pause
  exit /b 1
)

echo  [OK] Compiled successfully.
echo.
echo  [2/2] Starting StockTrade Pro web server...
echo.
echo  ============================================================
echo   Open your browser at:  http://localhost:8080
echo   Press Ctrl+C to stop the server.
echo  ============================================================
echo.

java -cp out com.stocktrading.Main

pause
