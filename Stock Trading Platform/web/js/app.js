/**
 * StockTrade Pro — Frontend Application
 * A fully-featured single-page trading dashboard.
 *
 * Architecture:
 *  - API   : Thin fetch wrapper for all REST calls
 *  - State : Centralized state object
 *  - App   : UI controller and event handlers
 *  - Chart : Canvas-based line chart renderer
 */

'use strict';

/* ════════════════════════════════════════════════════════════
   API CLIENT
════════════════════════════════════════════════════════════ */
const API = {
  token: null,

  _headers() {
    const h = { 'Content-Type': 'application/json' };
    if (this.token) h['X-Auth-Token'] = this.token;
    return h;
  },

  async _call(path, method = 'GET', body = null) {
    const opts = { method, headers: this._headers() };
    if (body) opts.body = JSON.stringify(body);
    try {
      const res = await fetch(path, opts);
      return await res.json();
    } catch (err) {
      return { success: false, message: 'Network error: ' + err.message };
    }
  },

  login   : (u, p)       => API._call('/api/auth/login',    'POST', { username: u, password: p }),
  register: (u, p, d)    => API._call('/api/auth/register', 'POST', { username: u, password: p, deposit: String(d) }),
  logout  : ()           => API._call('/api/auth/logout',   'POST'),
  me      : ()           => API._call('/api/auth/me'),

  market  : ()           => API._call('/api/market'),
  stock   : (sym)        => API._call(`/api/market/stock?symbol=${sym}`),
  movers  : ()           => API._call('/api/market/movers'),

  buy     : (sym, qty)   => API._call('/api/trade/buy',  'POST', { symbol: sym, quantity: String(qty) }),
  sell    : (sym, qty)   => API._call('/api/trade/sell', 'POST', { symbol: sym, quantity: String(qty) }),

  portfolio    : ()      => API._call('/api/portfolio'),
  transactions : ()      => API._call('/api/transactions'),
  performance  : ()      => API._call('/api/performance'),
};

/* ════════════════════════════════════════════════════════════
   CANVAS CHART RENDERER
════════════════════════════════════════════════════════════ */
const Chart = {
  /**
   * Draws a beautiful line chart with gradient fill on a canvas element.
   * @param {HTMLCanvasElement} canvas
   * @param {number[]} prices
   * @param {boolean} isPositive  — green if true, red if false
   */
  draw(canvas, prices, isPositive) {
    if (!canvas || prices.length < 2) return;

    const dpr  = window.devicePixelRatio || 1;
    const rect  = canvas.getBoundingClientRect();
    canvas.width  = rect.width  * dpr;
    canvas.height = (canvas.getAttribute('height') || 160) * dpr;

    const ctx = canvas.getContext('2d');
    ctx.scale(dpr, dpr);

    const w = rect.width;
    const h = parseInt(canvas.getAttribute('height')) || 160;

    ctx.clearRect(0, 0, w, h);
    ctx.fillStyle = 'rgba(8, 15, 34, 0.6)';
    ctx.fillRect(0, 0, w, h);

    const pL = 52, pR = 12, pT = 12, pB = 24;
    const cW  = w - pL - pR;
    const cH  = h - pT - pB;

    const min   = Math.min(...prices);
    const max   = Math.max(...prices);
    const range = max - min || 1;

    const toX = i  => pL + (i / (prices.length - 1)) * cW;
    const toY = p  => pT + cH - ((p - min) / range) * cH;

    // Grid lines
    ctx.strokeStyle = 'rgba(255,255,255,0.06)';
    ctx.lineWidth = 1;
    for (let i = 0; i <= 4; i++) {
      const y = pT + (i / 4) * cH;
      ctx.beginPath(); ctx.moveTo(pL, y); ctx.lineTo(w - pR, y); ctx.stroke();
    }

    // Gradient fill
    const grad = ctx.createLinearGradient(0, pT, 0, h - pB);
    if (isPositive) {
      grad.addColorStop(0,   'rgba(0,230,118,0.28)');
      grad.addColorStop(0.6, 'rgba(0,230,118,0.06)');
      grad.addColorStop(1,   'rgba(0,230,118,0)');
    } else {
      grad.addColorStop(0,   'rgba(255,23,68,0.28)');
      grad.addColorStop(0.6, 'rgba(255,23,68,0.06)');
      grad.addColorStop(1,   'rgba(255,23,68,0)');
    }

    ctx.beginPath();
    ctx.moveTo(toX(0), toY(prices[0]));
    prices.forEach((p, i) => { if (i > 0) ctx.lineTo(toX(i), toY(p)); });
    ctx.lineTo(toX(prices.length - 1), h - pB);
    ctx.lineTo(toX(0), h - pB);
    ctx.closePath();
    ctx.fillStyle = grad;
    ctx.fill();

    // Price line
    ctx.beginPath();
    ctx.moveTo(toX(0), toY(prices[0]));
    prices.forEach((p, i) => { if (i > 0) ctx.lineTo(toX(i), toY(p)); });
    ctx.strokeStyle = isPositive ? '#00e676' : '#ff1744';
    ctx.lineWidth   = 2;
    ctx.lineJoin    = 'round';
    ctx.lineCap     = 'round';
    ctx.stroke();

    // End dot
    const lastX = toX(prices.length - 1);
    const lastY = toY(prices[prices.length - 1]);
    ctx.beginPath();
    ctx.arc(lastX, lastY, 4, 0, Math.PI * 2);
    ctx.fillStyle   = isPositive ? '#00e676' : '#ff1744';
    ctx.shadowColor = isPositive ? '#00e676' : '#ff1744';
    ctx.shadowBlur  = 8;
    ctx.fill();
    ctx.shadowBlur  = 0;

    // Y-axis labels
    ctx.fillStyle  = 'rgba(136,146,164,0.8)';
    ctx.font       = `${10 * dpr}px JetBrains Mono, monospace`;
    ctx.textAlign  = 'right';
    ctx.scale(1/dpr, 1/dpr);   // reset scale for text
    ctx.scale(dpr, dpr);
    for (let i = 0; i <= 4; i++) {
      const val = min + ((4 - i) / 4) * range;
      const y   = pT + (i / 4) * cH;
      ctx.fillText('$' + val.toFixed(2), pL - 4, y + 4);
    }
  },

  /**
   * Draws a donut chart for portfolio allocation.
   * @param {HTMLCanvasElement} canvas
   * @param {{ label:string, value:number }[]} slices
   */
  drawDonut(canvas, slices) {
    if (!canvas || !slices.length) return;

    const dpr  = window.devicePixelRatio || 1;
    const W    = canvas.parentElement.clientWidth || 400;
    const H    = parseInt(canvas.getAttribute('height')) || 220;
    canvas.width  = W * dpr;
    canvas.height = H * dpr;
    canvas.style.width  = W + 'px';
    canvas.style.height = H + 'px';

    const ctx  = canvas.getContext('2d');
    ctx.scale(dpr, dpr);

    const cx = W * 0.38;
    const cy = H / 2;
    const r  = Math.min(cx, cy) * 0.82;
    const ir = r * 0.55;

    const colors = [
      '#00d4ff','#00e676','#7c3aed','#ffd600','#ff1744',
      '#ff6d00','#00bcd4','#e040fb','#69f0ae','#ff4081'
    ];

    const total = slices.reduce((s, x) => s + x.value, 0) || 1;
    let   angle = -Math.PI / 2;

    ctx.clearRect(0, 0, W, H);

    slices.forEach((slice, i) => {
      const sweep = (slice.value / total) * Math.PI * 2;
      const color = colors[i % colors.length];

      ctx.beginPath();
      ctx.arc(cx, cy, r,  angle, angle + sweep);
      ctx.arc(cx, cy, ir, angle + sweep, angle, true);
      ctx.closePath();
      ctx.fillStyle = color;
      ctx.fill();

      ctx.beginPath();
      ctx.arc(cx, cy, r,  angle, angle + sweep);
      ctx.arc(cx, cy, ir, angle + sweep, angle, true);
      ctx.closePath();
      ctx.strokeStyle = 'rgba(4,9,26,0.8)';
      ctx.lineWidth   = 3;
      ctx.stroke();

      angle += sweep;
    });

    // Center text
    ctx.textAlign    = 'center';
    ctx.fillStyle    = '#f0f4ff';
    ctx.font         = `bold ${14}px Inter, sans-serif`;
    ctx.fillText('Portfolio', cx, cy - 6);
    ctx.fillStyle    = '#8892a4';
    ctx.font         = `${11}px Inter, sans-serif`;
    ctx.fillText('Allocation', cx, cy + 12);

    // Legend (right side)
    const lx   = W * 0.72;
    const step = 22;
    const startY = cy - (slices.length * step) / 2 + 10;
    slices.forEach((slice, i) => {
      const ly = startY + i * step;
      ctx.fillStyle = colors[i % colors.length];
      ctx.fillRect(lx - 26, ly - 7, 12, 12);

      ctx.fillStyle  = '#f0f4ff';
      ctx.font       = `500 ${11}px Inter, sans-serif`;
      ctx.textAlign  = 'left';
      ctx.fillText(slice.label, lx - 10, ly + 3);

      ctx.fillStyle  = '#8892a4';
      ctx.font       = `${10}px JetBrains Mono, monospace`;
      const pct = ((slice.value / total) * 100).toFixed(1);
      ctx.fillText(pct + '%', lx - 10, ly + 14);
    });
  },
};

/* ════════════════════════════════════════════════════════════
   HELPERS
════════════════════════════════════════════════════════════ */
const $ = id => document.getElementById(id);

function fmt(n)  { return '$' + Number(n).toLocaleString('en-US', { minimumFractionDigits:2, maximumFractionDigits:2 }); }
function fmtNum(n){ return Number(n).toLocaleString('en-US', { minimumFractionDigits:2, maximumFractionDigits:2 }); }
function fmtVol(n){ return Number(n).toLocaleString('en-US'); }

function colorClass(v) { return Number(v) >= 0 ? 'green' : 'red'; }

function changeHtml(change, pct) {
  const up  = Number(change) >= 0;
  const sym = up ? '▲' : '▼';
  const cls = up ? 'up' : 'down';
  return `<span class="change-chip ${cls}">${sym} ${Math.abs(Number(change)).toFixed(2)} (${Math.abs(Number(pct)).toFixed(2)}%)</span>`;
}

/* ════════════════════════════════════════════════════════════
   TOAST NOTIFICATIONS
════════════════════════════════════════════════════════════ */
function showToast(msg, type = 'info') {
  const icons = { success:'✅', error:'❌', info:'ℹ️', buy:'🟢', sell:'🔴' };
  const div   = document.createElement('div');
  div.className  = `toast ${type}`;
  div.innerHTML  = `<span class="toast-icon">${icons[type] || icons.info}</span><span class="toast-msg">${msg}</span>`;
  $('toast-container').appendChild(div);
  setTimeout(() => div.remove(), 4200);
}

/* ════════════════════════════════════════════════════════════
   MAIN APP CONTROLLER
════════════════════════════════════════════════════════════ */
const App = {

  // ── State ────────────────────────────────────────────────
  user         : null,
  marketData   : [],
  portfolioData: null,
  txFilter     : 'all',
  allTxns      : [],
  tradeType    : 'buy',
  modalStock   : null,
  refreshTimer : null,
  prevPrices   : {},

  // ── Initialization ───────────────────────────────────────
  async init() {
    const token = localStorage.getItem('stp_token');
    if (token) {
      API.token = token;
      const res = await API.me();
      if (res.success) {
        this.user = res;
        this.showApp();
        return;
      } else {
        localStorage.removeItem('stp_token');
        API.token = null;
      }
    }
    $('loading-screen').classList.add('hidden');
    $('auth-screen').classList.remove('hidden');
  },

  // ── Auth Tabs ────────────────────────────────────────────
  showAuthTab(tab) {
    $('tab-login').classList.toggle('active', tab === 'login');
    $('tab-register').classList.toggle('active', tab === 'register');
    $('form-login').classList.toggle('hidden', tab !== 'login');
    $('form-register').classList.toggle('hidden', tab !== 'register');
    $('login-error').innerHTML = '';
    $('register-error').innerHTML = '';
  },

  // ── Login ────────────────────────────────────────────────
  async login() {
    const username = $('login-username').value.trim();
    const password = $('login-password').value.trim();
    if (!username || !password) { $('login-error').innerHTML = `<div class="auth-error">Please fill in all fields.</div>`; return; }

    $('btn-login').textContent = 'Logging in…';
    $('btn-login').disabled    = true;

    const res = await API.login(username, password);

    $('btn-login').textContent = 'Login to Account';
    $('btn-login').disabled    = false;

    if (!res.success) {
      $('login-error').innerHTML = `<div class="auth-error">${res.message}</div>`;
      return;
    }

    API.token = res.token;
    localStorage.setItem('stp_token', res.token);
    this.user = res;
    this.showApp();
  },

  // ── Register ─────────────────────────────────────────────
  async register() {
    const username = $('reg-username').value.trim();
    const password = $('reg-password').value.trim();
    const deposit  = parseFloat($('reg-deposit').value) || 10000;

    if (!username || !password) { $('register-error').innerHTML = `<div class="auth-error">Please fill in all fields.</div>`; return; }

    $('btn-register').textContent = 'Creating…';
    $('btn-register').disabled    = true;

    const res = await API.register(username, password, deposit);

    $('btn-register').textContent = 'Create Account';
    $('btn-register').disabled    = false;

    if (!res.success) {
      $('register-error').innerHTML = `<div class="auth-error">${res.message}</div>`;
      return;
    }

    API.token = res.token;
    localStorage.setItem('stp_token', res.token);
    this.user = res;
    this.showApp();
    showToast(`Welcome, ${res.username}! Account created with ${fmt(res.cashBalance)}.`, 'success');
  },

  // ── Logout ───────────────────────────────────────────────
  async logout() {
    await API.logout();
    API.token = null;
    localStorage.removeItem('stp_token');
    this.user = null;
    clearInterval(this.refreshTimer);
    $('app-screen').classList.add('hidden');
    $('auth-screen').classList.remove('hidden');
    $('login-password').value = '';
  },

  // ── Show App ─────────────────────────────────────────────
  showApp() {
    $('loading-screen').classList.add('hidden');
    $('auth-screen').classList.add('hidden');
    $('app-screen').classList.remove('hidden');

    $('nav-username').textContent = this.user.username;
    this.updateNavBalance(this.user.cashBalance, this.user.cashBalance);

    this.populateTradeSelector();
    this.showView('market');
    this.startAutoRefresh();
  },

  // ── View Management ──────────────────────────────────────
  showView(view) {
    ['market','portfolio','transactions','performance'].forEach(v => {
      $(`view-${v}`).classList.toggle('hidden', v !== view);
      $(`nav-${v}`).classList.toggle('active',  v === view);
    });

    if      (view === 'market')       this.loadMarket();
    else if (view === 'portfolio')    this.loadPortfolio();
    else if (view === 'transactions') this.loadTransactions();
    else if (view === 'performance')  this.loadPerformance();
  },

  // ── Auto Refresh ─────────────────────────────────────────
  startAutoRefresh() {
    this.loadMarket();
    this.refreshTimer = setInterval(() => {
      const activeView = ['market','portfolio','transactions','performance'].find(v =>
        !$(`view-${v}`).classList.contains('hidden'));
      if (activeView === 'market')    this.loadMarket(true);
      if (activeView === 'portfolio') this.loadPortfolio(true);
    }, 3000);
  },

  // ══════════════════════════════════════════════════════════
  // MARKET
  // ══════════════════════════════════════════════════════════

  async loadMarket(silent = false) {
    const res = await API.market();
    if (!res.success) return;
    this.marketData = res.stocks;
    this.renderMarket(res.stocks);
    this.renderTicker(res.stocks);
    // Update trade panel price if a stock is selected
    if ($('trade-symbol').value) this.onTradeStockChange(true);
  },

  renderMarket(stocks) {
    const tbody = $('market-tbody');
    if (!tbody) return;

    // Build map for quick lookup
    const current = {};
    stocks.forEach(s => current[s.symbol] = s.currentPrice);

    stocks.forEach(stock => {
      const up      = Number(stock.changePercent) >= 0;
      const rowId   = `row-${stock.symbol}`;
      let   row     = document.getElementById(rowId);

      const prevPrice = this.prevPrices[stock.symbol];
      const priceUp   = prevPrice !== undefined && Number(stock.currentPrice) > prevPrice;
      const priceDn   = prevPrice !== undefined && Number(stock.currentPrice) < prevPrice;
      this.prevPrices[stock.symbol] = Number(stock.currentPrice);

      const flashCls = priceUp ? 'flash-up' : priceDn ? 'flash-down' : '';

      const html = `
        <td><strong class="td-symbol">${stock.symbol}</strong></td>
        <td class="td-name">${stock.companyName}</td>
        <td><span class="sector-badge">${stock.sector}</span></td>
        <td class="right td-price ${flashCls}" id="price-${stock.symbol}">${fmt(stock.currentPrice)}</td>
        <td class="right">${changeHtml(stock.change, stock.changePercent)}</td>
        <td class="right" style="color:var(--text-2);font-size:0.8rem">${fmtVol(stock.volume)}</td>`;

      if (row) {
        row.innerHTML = html;
      } else {
        row = document.createElement('tr');
        row.className   = 'stock-row';
        row.id          = rowId;
        row.innerHTML   = html;
        row.onclick     = () => this.openModal(stock.symbol);
        tbody.appendChild(row);
      }

      // Re-trigger animation
      if (flashCls) {
        const priceTd = document.getElementById(`price-${stock.symbol}`);
        if (priceTd) {
          void priceTd.offsetWidth; // reflow trick
          priceTd.className = `right td-price ${flashCls}`;
        }
      }
    });
  },

  renderTicker(stocks) {
    const track = $('ticker-track');
    if (!track) return;

    // Build two copies for seamless scroll loop
    const html = stocks.map(s => {
      const up  = Number(s.changePercent) >= 0;
      const sym = up ? '▲' : '▼';
      const cls = up ? 'up' : 'down';
      return `<div class="ticker-item">
        <span class="ticker-sym">${s.symbol}</span>
        <span class="ticker-price">${fmt(s.currentPrice)}</span>
        <span class="ticker-chg ${cls}">${sym}${Math.abs(Number(s.changePercent)).toFixed(2)}%</span>
      </div>`;
    }).join('');

    track.innerHTML = html + html; // duplicate for seamless loop
  },

  // ══════════════════════════════════════════════════════════
  // TRADE PANEL
  // ══════════════════════════════════════════════════════════

  async populateTradeSelector() {
    const res = await API.market();
    if (!res.success) return;
    const sel = $('trade-symbol');
    res.stocks.forEach(s => {
      const opt = document.createElement('option');
      opt.value      = s.symbol;
      opt.textContent = `${s.symbol} — ${s.companyName}`;
      sel.appendChild(opt);
    });
  },

  onTradeStockChange(silent = false) {
    const sym   = $('trade-symbol').value;
    const stock = this.marketData.find(s => s.symbol === sym);
    if (!stock) {
      $('trade-price').textContent = '$—';
      $('trade-price-chg').innerHTML = '';
      return;
    }
    const up = Number(stock.changePercent) >= 0;
    $('trade-price').textContent         = fmt(stock.currentPrice);
    $('trade-price').style.color         = up ? 'var(--green)' : 'var(--red)';
    $('trade-price-chg').innerHTML       = changeHtml(stock.change, stock.changePercent);
    this.updateCostEstimate();
  },

  setTradeType(type) {
    this.tradeType = type;
    $('tab-buy').classList.toggle('active',  type === 'buy');
    $('tab-sell').classList.toggle('active', type === 'sell');
    const btn = $('btn-execute-trade');
    btn.textContent = type === 'buy' ? 'BUY STOCK' : 'SELL STOCK';
    btn.className   = `btn-trade ${type}`;
    $('est-label').textContent = type === 'buy' ? 'Total Cost' : 'Total Revenue';
    this.updateCostEstimate();
  },

  updateCostEstimate() {
    const sym   = $('trade-symbol').value;
    const qty   = parseInt($('trade-qty').value) || 0;
    const stock = this.marketData.find(s => s.symbol === sym);
    const price = stock ? Number(stock.currentPrice) : 0;
    const total = price * qty;

    $('est-price').textContent = price ? fmt(price) : '$—';
    $('est-qty').textContent   = qty;
    $('est-total').textContent = qty && price ? fmt(total) : '$—';
  },

  async executeTrade() {
    const sym = $('trade-symbol').value;
    const qty = parseInt($('trade-qty').value);

    if (!sym)    { showToast('Please select a stock.', 'error'); return; }
    if (!qty > 0){ showToast('Please enter a valid quantity.', 'error'); return; }
    if (qty <= 0){ showToast('Quantity must be at least 1.', 'error'); return; }

    const btn = $('btn-execute-trade');
    btn.disabled    = true;
    btn.textContent = 'Processing…';

    const res = this.tradeType === 'buy' ? await API.buy(sym, qty) : await API.sell(sym, qty);

    btn.disabled    = false;
    btn.textContent = this.tradeType === 'buy' ? 'BUY STOCK' : 'SELL STOCK';

    if (!res.success) {
      showToast(res.message, 'error');
      return;
    }

    const t = res.transaction;
    showToast(`${t.type}: ${t.quantity} × ${t.symbol} @ ${fmt(t.price)} = ${fmt(t.total)}`, t.type === 'BUY' ? 'buy' : 'sell');

    // Update navbar balance
    this.updateNavBalance(res.newBalance, null);
    this.user.cashBalance = res.newBalance;
    $('trade-qty').value = '';
    this.updateCostEstimate();
  },

  // ══════════════════════════════════════════════════════════
  // PORTFOLIO
  // ══════════════════════════════════════════════════════════

  async loadPortfolio(silent = false) {
    const res = await API.portfolio();
    if (!res.success) return;
    this.portfolioData = res;
    this.updateNavBalance(res.cashBalance, res.netWorth);
    this.renderPortfolioStats(res);
    this.renderHoldings(res.holdings);
  },

  renderPortfolioStats(data) {
    const pnlCls = Number(data.overallPnL) >= 0 ? 'green' : 'red';
    $('portfolio-stats').innerHTML = `
      <div class="stat-card blue">
        <div class="stat-card-label">Cash Balance</div>
        <div class="stat-card-value">${fmt(data.cashBalance)}</div>
      </div>
      <div class="stat-card">
        <div class="stat-card-label">Portfolio Equity</div>
        <div class="stat-card-value" style="color:var(--blue)">${fmt(data.totalEquity)}</div>
      </div>
      <div class="stat-card">
        <div class="stat-card-label">Net Worth</div>
        <div class="stat-card-value" style="color:var(--text-1)">${fmt(data.netWorth)}</div>
      </div>
      <div class="stat-card ${pnlCls}">
        <div class="stat-card-label">Overall P&L</div>
        <div class="stat-card-value">${Number(data.overallPnL) >= 0 ? '+' : ''}${fmt(data.overallPnL)}</div>
        <div class="stat-card-sub">Unrealized: ${Number(data.unrealizedPnL) >= 0 ? '+' : ''}${fmt(data.unrealizedPnL)}</div>
      </div>`;
  },

  renderHoldings(holdings) {
    const grid = $('holdings-grid');
    if (!holdings || holdings.length === 0) {
      grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1">
        <div class="icon">📭</div>
        <h3>Portfolio is Empty</h3>
        <p>Buy stocks from the Market tab to start building your portfolio.</p>
      </div>`;
      return;
    }

    grid.innerHTML = holdings.map(h => {
      const pnl      = Number(h.unrealizedPnL);
      const pnlPos   = pnl >= 0;
      const pnlColor = pnlPos ? 'var(--green)' : 'var(--red)';
      const pnlPct   = Number(h.pnlPercent);
      const barPct   = Math.min(Math.abs(pnlPct) * 2, 100);
      const chgCls   = Number(h.changePercent) >= 0 ? 'up' : 'down';

      return `
        <div class="holding-card">
          <div class="hc-top">
            <div>
              <div class="hc-symbol">${h.symbol}</div>
              <div class="hc-name">${h.companyName}</div>
            </div>
            <div>
              <div class="hc-price">${fmt(h.currentPrice)}</div>
              <div class="hc-chg ${chgCls}">${Number(h.changePercent) >= 0 ? '▲' : '▼'} ${Math.abs(Number(h.changePercent)).toFixed(2)}%</div>
            </div>
          </div>
          <div class="hc-stats">
            <div class="hc-stat">
              <div class="hc-stat-label">Quantity</div>
              <div class="hc-stat-value">${h.quantity}</div>
            </div>
            <div class="hc-stat">
              <div class="hc-stat-label">Avg Cost</div>
              <div class="hc-stat-value">${fmt(h.avgCost)}</div>
            </div>
            <div class="hc-stat">
              <div class="hc-stat-label">Market Value</div>
              <div class="hc-stat-value">${fmt(h.marketValue)}</div>
            </div>
            <div class="hc-stat">
              <div class="hc-stat-label">Invested</div>
              <div class="hc-stat-value">${fmt(h.totalInvested)}</div>
            </div>
          </div>
          <div class="pnl-bar-wrap">
            <div class="pnl-bar ${pnlPos ? 'pos' : 'neg'}" style="width:${barPct}%"></div>
          </div>
          <div class="hc-pnl">
            <span class="hc-pnl-label">Unrealized P&L</span>
            <span style="color:${pnlColor};font-family:var(--mono);font-weight:600">
              ${pnlPos ? '+' : ''}${fmt(pnl)} (${pnlPos ? '+' : ''}${pnlPct.toFixed(2)}%)
            </span>
          </div>
        </div>`;
    }).join('');
  },

  // ══════════════════════════════════════════════════════════
  // TRANSACTIONS
  // ══════════════════════════════════════════════════════════

  async loadTransactions() {
    const res = await API.transactions();
    if (!res.success) return;
    this.allTxns = res.transactions;
    this.renderTransactions();
  },

  setTxFilter(f) {
    this.txFilter = f;
    ['all','buy','sell'].forEach(v => $(`filter-${v}`).classList.toggle('active', v === f));
    this.renderTransactions();
  },

  renderTransactions() {
    const txns  = this.allTxns.filter(t =>
      this.txFilter === 'all' ? true : t.type.toLowerCase() === this.txFilter);
    const tbody = $('tx-tbody');

    if (!txns.length) {
      tbody.innerHTML = `<tr><td colspan="8" style="text-align:center;padding:40px;color:var(--text-2)">No transactions found.</td></tr>`;
      return;
    }

    tbody.innerHTML = txns.map(t => `
      <tr>
        <td style="color:var(--text-2);font-size:0.78rem">${t.id}</td>
        <td><span class="type-badge ${t.type.toLowerCase()}">${t.type}</span></td>
        <td style="color:var(--gold);font-weight:700">${t.symbol}</td>
        <td style="color:var(--text-2);font-family:var(--sans);font-size:0.82rem">${t.company}</td>
        <td class="right">${t.quantity}</td>
        <td class="right">${fmt(t.price)}</td>
        <td class="right" style="font-weight:600">${fmt(t.total)}</td>
        <td style="color:var(--text-2);font-size:0.8rem">${t.timestamp}</td>
      </tr>`).join('');
  },

  // ══════════════════════════════════════════════════════════
  // PERFORMANCE / ANALYTICS
  // ══════════════════════════════════════════════════════════

  async loadPerformance() {
    const [perfRes, moversRes, portfolioRes] = await Promise.all([
      API.performance(), API.movers(), API.portfolio()
    ]);

    if (perfRes.success) this.renderPerfSummary(perfRes);
    if (moversRes.success) {
      this.renderMovers($('gainers-list'), moversRes.gainers, true);
      this.renderMovers($('losers-list'),  moversRes.losers,  false);
    }
    if (portfolioRes.success) {
      this.renderAllocChart(portfolioRes.holdings);
    }
  },

  renderPerfSummary(d) {
    const pnlPos  = Number(d.overallPnL) >= 0;
    const retPos  = Number(d.returnPercent) >= 0;
    const pnlClr  = pnlPos ? 'var(--green)' : 'var(--red)';

    const rows = [
      { name: 'Initial Deposit',    val: fmt(d.initialDeposit),  clr: 'var(--text-1)' },
      { name: 'Cash Balance',       val: fmt(d.cashBalance),      clr: 'var(--blue)'  },
      { name: 'Portfolio Equity',   val: fmt(d.totalEquity),      clr: 'var(--blue)'  },
      { name: 'Net Worth',          val: fmt(d.netWorth),         clr: 'var(--text-1)', bold: true },
      { name: 'Overall P&L',        val: (pnlPos ? '+' : '') + fmt(d.overallPnL),   clr: pnlClr },
      { name: 'Return on Capital',  val: (retPos ? '+' : '') + Number(d.returnPercent).toFixed(2) + '%', clr: pnlClr },
      { name: 'Unrealized P&L',     val: (Number(d.unrealizedPnL) >= 0 ? '+' : '') + fmt(d.unrealizedPnL), clr: pnlClr },
      { name: 'Realized P&L',       val: (Number(d.realizedPnL)   >= 0 ? '+' : '') + fmt(d.realizedPnL),  clr: pnlClr },
      { name: 'Total Trades',       val: d.totalTrades, clr: 'var(--text-1)' },
      { name: 'Buy Orders',         val: d.buyTrades,   clr: 'var(--green)' },
      { name: 'Sell Orders',        val: d.sellTrades,  clr: 'var(--red)'   },
    ];

    $('perf-summary').innerHTML = rows.map(r => `
      <div class="perf-stat-row">
        <span class="perf-stat-name">${r.name}</span>
        <span class="perf-stat-value" style="color:${r.clr};${r.bold ? 'font-size:1.1rem' : ''}">${r.val}</span>
      </div>`).join('');
  },

  renderMovers(el, stocks, isGainer) {
    if (!el || !stocks.length) {
      el.innerHTML = `<div style="color:var(--text-2);font-size:0.85rem;padding:10px">No data yet — wait for prices to update.</div>`;
      return;
    }
    el.innerHTML = stocks.map((s, i) => `
      <div class="mover-item">
        <span class="mover-rank">${i + 1}</span>
        <span class="mover-sym">${s.symbol}</span>
        <span class="mover-price">${fmt(s.currentPrice)}</span>
        <span class="mover-chg ${isGainer ? 'up' : 'down'}">
          ${isGainer ? '▲' : '▼'}${Math.abs(Number(s.changePercent)).toFixed(2)}%
        </span>
      </div>`).join('');
  },

  renderAllocChart(holdings) {
    const canvas = $('alloc-chart');
    if (!holdings || !holdings.length) {
      if (canvas) {
        const ctx = canvas.getContext('2d');
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        ctx.fillStyle = 'rgba(136,146,164,0.5)';
        ctx.font = '13px Inter';
        ctx.textAlign = 'center';
        ctx.fillText('No holdings — buy stocks first', canvas.parentElement.clientWidth / 2, 110);
      }
      return;
    }

    const slices = holdings.map(h => ({
      label: h.symbol,
      value: Number(h.marketValue)
    })).sort((a, b) => b.value - a.value);

    Chart.drawDonut(canvas, slices);
  },

  // ══════════════════════════════════════════════════════════
  // STOCK DETAIL MODAL
  // ══════════════════════════════════════════════════════════

  async openModal(symbol) {
    const res = await API.stock(symbol);
    if (!res.success) { showToast('Could not load stock data.', 'error'); return; }
    const s = res.stock;
    this.modalStock = s;

    $('modal-symbol').textContent = s.symbol;
    $('modal-name').textContent   = `${s.companyName} · ${s.sector}`;

    const up = Number(s.changePercent) >= 0;
    $('modal-ohlcv').innerHTML = `
      <div class="ohlcv-item">
        <div class="ohlcv-label">Current</div>
        <div class="ohlcv-value" style="color:${up ? 'var(--green)' : 'var(--red)'}">${fmt(s.currentPrice)}</div>
      </div>
      <div class="ohlcv-item">
        <div class="ohlcv-label">Open</div>
        <div class="ohlcv-value">${fmt(s.openPrice)}</div>
      </div>
      <div class="ohlcv-item">
        <div class="ohlcv-label">High</div>
        <div class="ohlcv-value" style="color:var(--green)">${fmt(s.highPrice)}</div>
      </div>
      <div class="ohlcv-item">
        <div class="ohlcv-label">Low</div>
        <div class="ohlcv-value" style="color:var(--red)">${fmt(s.lowPrice)}</div>
      </div>`;

    // Draw chart
    const canvas = $('modal-chart-canvas');
    // Wait for modal to be visible so getBoundingClientRect works
    $('stock-modal').classList.remove('hidden');
    requestAnimationFrame(() => {
      const prices = (s.priceHistory || []).map(Number);
      Chart.draw(canvas, prices.length ? prices : [Number(s.openPrice), Number(s.currentPrice)], up);
    });

    $('modal-qty').value = '';
  },

  closeModal(event) {
    if (!event || event.target === $('stock-modal')) {
      $('stock-modal').classList.add('hidden');
      this.modalStock = null;
    }
  },

  async modalTrade(type) {
    if (!this.modalStock) return;
    const qty = parseInt($('modal-qty').value);
    if (!qty || qty <= 0) { showToast('Enter a valid quantity.', 'error'); return; }

    const $btn  = $(type === 'buy' ? 'modal-btn-buy' : 'modal-btn-sell');
    $btn.disabled = true;

    const res = type === 'buy'
      ? await API.buy(this.modalStock.symbol, qty)
      : await API.sell(this.modalStock.symbol, qty);

    $btn.disabled = false;

    if (!res.success) { showToast(res.message, 'error'); return; }

    const t = res.transaction;
    showToast(`${t.type}: ${t.quantity} × ${t.symbol} @ ${fmt(t.price)}`, t.type === 'BUY' ? 'buy' : 'sell');
    this.user.cashBalance = res.newBalance;
    this.updateNavBalance(res.newBalance, null);
    $('modal-qty').value = '';
    this.closeModal();
  },

  // ══════════════════════════════════════════════════════════
  // NAV BALANCE UPDATE
  // ══════════════════════════════════════════════════════════

  updateNavBalance(cash, netWorth) {
    if (cash !== null && cash !== undefined) {
      $('nav-cash').textContent = fmt(cash);
    }
    if (netWorth !== null && netWorth !== undefined) {
      $('nav-networth').textContent = fmt(netWorth);
    }
  },
};

/* ════════════════════════════════════════════════════════════
   KEYBOARD SHORTCUTS
════════════════════════════════════════════════════════════ */
document.addEventListener('keydown', e => {
  if (e.key === 'Escape') App.closeModal();

  if ($('auth-screen') && !$('auth-screen').classList.contains('hidden')) {
    if (e.key === 'Enter') {
      if (!$('form-register').classList.contains('hidden')) App.register();
      else App.login();
    }
  }
});

/* ════════════════════════════════════════════════════════════
   BOOTSTRAP
════════════════════════════════════════════════════════════ */
document.addEventListener('DOMContentLoaded', () => App.init());
