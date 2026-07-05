/**
 * app.js — SPA Router, navigation, global state, and initialization
 *
 * Architecture:
 *   HTML + CSS + JavaScript (this file = SPA Router)
 *       ↓
 *   Spring Boot REST API (port 8080)
 *       ↓
 *   data/bookings.txt | data/rooms.txt  (File I/O)
 */

const App = (() => {

    // ─── State ─────────────────────────────────────────────
    let currentView = 'home';

    // Map view names to element IDs and nav link IDs
    const VIEWS = {
        home:      { el: 'view-home',      nav: 'nav-home' },
        rooms:     { el: 'view-rooms',     nav: 'nav-rooms' },
        booking:   { el: 'view-booking',   nav: null },
        dashboard: { el: 'view-dashboard', nav: 'nav-dashboard' },
        detail:    { el: 'view-detail',    nav: null }
    };

    // ─── Router ─────────────────────────────────────────────

    /**
     * Navigate to a view by name.
     * @param {string} viewName  — one of: home | rooms | booking | dashboard | detail
     * @param {Object} params    — optional params passed to view's onEnter()
     */
    function navigateTo(viewName, params = {}) {
        if (!VIEWS[viewName]) return;

        currentView = viewName;

        // Hide all views
        Object.values(VIEWS).forEach(v => {
            document.getElementById(v.el)?.classList.remove('active');
        });

        // Show target view
        document.getElementById(VIEWS[viewName].el)?.classList.add('active');

        // Update nav link active state
        document.querySelectorAll('.nav__link').forEach(l => l.classList.remove('active'));
        const activeNav = VIEWS[viewName].nav;
        if (activeNav) document.getElementById(activeNav)?.classList.add('active');

        // Scroll to top
        window.scrollTo({ top: 0, behavior: 'smooth' });

        // Call view lifecycle hooks
        switch (viewName) {
            case 'rooms':     RoomsModule.onEnter(params);     break;
            case 'dashboard': DashboardModule.onEnter(params); break;
        }
    }

    // ─── Init ───────────────────────────────────────────────

    function init() {
        // Init all modules
        RoomsModule.init();
        BookingModule.init();
        DashboardModule.init();

        // Bind global nav links
        bindNavigation();

        // Bind home page buttons
        bindHomePage();

        // Load initial stats
        loadHomeStats();

        // Start on home view
        navigateTo('home');
    }

    // ─── Navigation Bindings ────────────────────────────────

    function bindNavigation() {
        // Nav links
        document.querySelectorAll('[data-view]').forEach(el => {
            el.addEventListener('click', (e) => {
                e.preventDefault();
                const view  = el.dataset.view;
                const type  = el.dataset.type || '';
                navigateTo(view, type ? { type } : {});
            });
        });

        // Logo click → home
        document.getElementById('nav-logo')?.addEventListener('click', () => navigateTo('home'));
        document.getElementById('nav-logo')?.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') navigateTo('home');
        });
    }

    // ─── Home Page ──────────────────────────────────────────

    function bindHomePage() {
        // Hero search button
        document.getElementById('home-search-btn')?.addEventListener('click', () => {
            const checkIn  = document.getElementById('hs-checkin').value;
            const checkOut = document.getElementById('hs-checkout').value;
            const type     = document.getElementById('hs-type').value;
            const guests   = document.getElementById('hs-guests').value;

            navigateTo('rooms', { checkIn, checkOut, type, guests });
        });

        // Set min dates on home search
        const today = new Date().toISOString().split('T')[0];
        const hsCheckin  = document.getElementById('hs-checkin');
        const hsCheckout = document.getElementById('hs-checkout');
        if (hsCheckin)  hsCheckin.min  = today;
        if (hsCheckout) hsCheckout.min = today;

        hsCheckin?.addEventListener('change', () => {
            if (hsCheckout) hsCheckout.min = hsCheckin.value || today;
        });

        // Category card buttons (they use data-view & data-type — handled above)
    }

    // ─── Home Stats ─────────────────────────────────────────

    async function loadHomeStats() {
        try {
            const [roomStats, bookingStats] = await Promise.all([
                Api.getRoomStats(),
                Api.getBookingStats()
            ]);

            animateCounter('stat-available', roomStats.availableRooms || 0);
            animateCounter('stat-bookings',  bookingStats.confirmedBookings || 0);
            document.getElementById('stat-total-rooms').textContent = roomStats.totalRooms || 15;

        } catch (err) {
            // Backend not running yet — show placeholders
            document.getElementById('stat-available').textContent = '15';
            document.getElementById('stat-bookings').textContent  = '0';
        }
    }

    // ─── Toast Notification ─────────────────────────────────

    let toastTimer = null;

    /**
     * Show a toast notification.
     * @param {string} message — message text
     * @param {string} type    — 'success' | 'error' | 'info'
     * @param {number} duration — ms (default 3500)
     */
    function showToast(message, type = 'info', duration = 3500) {
        const toast = document.getElementById('toast');
        const msg   = document.getElementById('toast-message');

        if (!toast || !msg) return;

        // Clear any existing timer
        if (toastTimer) clearTimeout(toastTimer);

        msg.textContent = message;
        toast.className = `toast toast--${type}`;
        toast.classList.remove('hidden');

        toastTimer = setTimeout(() => {
            toast.classList.add('hidden');
        }, duration);
    }

    // ─── Utilities ───────────────────────────────────────────

    function animateCounter(id, target) {
        const el = document.getElementById(id);
        if (!el) return;

        let current  = 0;
        const step   = Math.ceil(target / 30);
        const timer  = setInterval(() => {
            current = Math.min(current + step, target);
            el.textContent = current;
            if (current >= target) clearInterval(timer);
        }, 30);
    }

    // ─── Public API ─────────────────────────────────────────
    return {
        init,
        navigateTo,
        showToast
    };

})();

// ─── Bootstrap ───────────────────────────────────────────
document.addEventListener('DOMContentLoaded', () => {
    App.init();
});
