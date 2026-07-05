/**
 * dashboard.js — My Bookings view: list all bookings, cancel, view details
 */

const DashboardModule = (() => {

    // ─── State ─────────────────────────────────────────────
    let allBookings     = [];
    let pendingCancelId = null;

    // ─── Init ───────────────────────────────────────────────
    function init() {
        bindSearchEvents();
        bindCancelModal();
        bindDetailBack();
    }

    // Called when dashboard view becomes active
    async function onEnter() {
        await loadBookings();
    }

    // ─── Load & Render ──────────────────────────────────────

    async function loadBookings(email = '') {
        showTableLoading();

        try {
            allBookings = await Api.getAllBookings(email);
            renderTable(allBookings);
            updateStats(allBookings);
        } catch (err) {
            console.error('Failed to load bookings:', err);
            showTableError();
        }
    }

    function renderTable(bookings) {
        const tbody   = document.getElementById('bookings-tbody');
        const wrapper = document.getElementById('bookings-table-wrapper');
        const empty   = document.getElementById('dashboard-empty');

        if (bookings.length === 0) {
            wrapper.classList.add('hidden');
            empty.classList.remove('hidden');
            return;
        }

        empty.classList.add('hidden');
        wrapper.classList.remove('hidden');

        tbody.innerHTML = bookings.map(b => `
            <tr>
                <td><span class="booking-id">${b.bookingId}</span></td>
                <td style="font-weight:600;color:var(--clr-text-1);">${escHtml(b.guestName)}</td>
                <td>
                    <div style="font-weight:600;">${b.roomType || ''} — Rm ${b.roomNumber || b.roomId}</div>
                    <div style="font-size:0.75rem;color:var(--clr-text-3);">${escHtml(b.email)}</div>
                </td>
                <td>${formatDate(b.checkIn)}</td>
                <td>${formatDate(b.checkOut)}</td>
                <td style="text-align:center;">${b.nights}</td>
                <td class="amount-cell">₹${b.totalAmount?.toLocaleString('en-IN')}</td>
                <td>
                    <span class="status-badge status--${b.status?.toLowerCase()}">
                        ${statusIcon(b.status)} ${b.status}
                    </span>
                </td>
                <td>
                    <div class="table-actions">
                        <button class="btn btn--ghost btn--sm"
                                onclick="DashboardModule.viewBookingDetail('${escAttr(b.bookingId)}')">
                            👁 View
                        </button>
                        ${b.status === 'CONFIRMED' ? `
                        <button class="btn btn--danger btn--sm"
                                onclick="DashboardModule.promptCancel('${escAttr(b.bookingId)}')">
                            ✕ Cancel
                        </button>` : ''}
                    </div>
                </td>
            </tr>
        `).join('');
    }

    function updateStats(bookings) {
        const confirmed = bookings.filter(b => b.status === 'CONFIRMED').length;
        const cancelled = bookings.filter(b => b.status === 'CANCELLED').length;
        const revenue   = bookings
            .filter(b => b.status === 'CONFIRMED')
            .reduce((sum, b) => sum + (b.totalAmount || 0), 0);

        document.getElementById('ds-total').textContent     = bookings.length;
        document.getElementById('ds-confirmed').textContent = confirmed;
        document.getElementById('ds-cancelled').textContent = cancelled;
        document.getElementById('ds-revenue').textContent   = `₹${revenue.toLocaleString('en-IN')}`;
    }

    // ─── Search ─────────────────────────────────────────────

    function bindSearchEvents() {
        document.getElementById('dash-search-btn')?.addEventListener('click', () => {
            const email = document.getElementById('dash-email').value.trim();
            loadBookings(email);
        });

        document.getElementById('dash-show-all-btn')?.addEventListener('click', () => {
            document.getElementById('dash-email').value = '';
            loadBookings();
        });

        document.getElementById('dash-email')?.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') document.getElementById('dash-search-btn').click();
        });
    }

    // ─── Cancel Modal ────────────────────────────────────────

    function promptCancel(bookingId) {
        pendingCancelId = bookingId;
        document.getElementById('cancel-booking-id-label').textContent = bookingId;
        document.getElementById('cancel-modal')?.classList.remove('hidden');
    }

    function bindCancelModal() {
        document.getElementById('confirm-cancel-btn')?.addEventListener('click', async () => {
            if (!pendingCancelId) return;

            document.getElementById('cancel-modal').classList.add('hidden');

            try {
                await Api.cancelBooking(pendingCancelId);
                App.showToast(`Booking ${pendingCancelId} cancelled. Refund initiated.`, 'success');
                pendingCancelId = null;
                await loadBookings();
            } catch (err) {
                App.showToast(err.message || 'Cancellation failed.', 'error');
            }
        });

        document.getElementById('dismiss-cancel-btn')?.addEventListener('click', () => {
            pendingCancelId = null;
            document.getElementById('cancel-modal')?.classList.add('hidden');
        });

        // Close modal on overlay click
        document.getElementById('cancel-modal')?.addEventListener('click', (e) => {
            if (e.target === document.getElementById('cancel-modal')) {
                document.getElementById('cancel-modal').classList.add('hidden');
            }
        });
    }

    // ─── Booking Detail View ─────────────────────────────────

    async function viewBookingDetail(bookingId) {
        try {
            const booking = await Api.getBookingById(bookingId);
            renderDetail(booking);
            App.navigateTo('detail');
        } catch (err) {
            App.showToast('Could not load booking details.', 'error');
        }
    }

    function renderDetail(b) {
        const container = document.getElementById('booking-detail-content');

        const txnRef = b.transactionRef || ('TXN' + Math.abs(b.bookingId?.hashCode?.() || Date.now()));
        const nights = b.nights || 1;
        const pricePerNight = b.pricePerNight || (b.totalAmount / nights);

        container.innerHTML = `
            <div class="detail-grid">
                <!-- Left: Booking + Guest Info -->
                <div style="display:flex;flex-direction:column;gap:var(--sp-lg);">

                    <!-- Status Banner -->
                    <div style="
                        background: ${b.status === 'CONFIRMED'
                            ? 'rgba(16,185,129,0.08)' : 'rgba(239,68,68,0.08)'};
                        border: 1px solid ${b.status === 'CONFIRMED'
                            ? 'rgba(16,185,129,0.25)' : 'rgba(239,68,68,0.25)'};
                        border-radius: var(--radius-lg);
                        padding: var(--sp-lg);
                        display: flex;
                        align-items: center;
                        justify-content: space-between;
                        gap: var(--sp-md);">
                        <div>
                            <div style="font-size:0.78rem;color:var(--clr-text-3);font-weight:600;text-transform:uppercase;letter-spacing:0.05em;margin-bottom:4px;">Booking Status</div>
                            <span class="status-badge status--${b.status?.toLowerCase()}">
                                ${statusIcon(b.status)} ${b.status}
                            </span>
                        </div>
                        <div style="text-align:right;">
                            <div style="font-size:0.78rem;color:var(--clr-text-3);font-weight:600;text-transform:uppercase;letter-spacing:0.05em;margin-bottom:4px;">Booking ID</div>
                            <span style="font-family:monospace;font-weight:700;">${b.bookingId}</span>
                        </div>
                    </div>

                    <!-- Guest Info Card -->
                    <div class="detail-card">
                        <div class="detail-card__header">
                            <h4>👤 Guest Information</h4>
                        </div>
                        <div class="detail-card__body">
                            <div class="detail-row">
                                <span class="dl">Full Name</span>
                                <span class="dv">${escHtml(b.guestName)}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Email</span>
                                <span class="dv">${escHtml(b.email)}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Phone</span>
                                <span class="dv">${escHtml(b.phone)}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Booked On</span>
                                <span class="dv">${b.createdAt ? b.createdAt.split('T')[0] : '—'}</span>
                            </div>
                        </div>
                    </div>

                    <!-- Stay Details Card -->
                    <div class="detail-card">
                        <div class="detail-card__header">
                            <h4>📅 Stay Details</h4>
                        </div>
                        <div class="detail-card__body">
                            <div class="detail-row">
                                <span class="dl">Room</span>
                                <span class="dv">${b.roomType || ''} — Room ${b.roomNumber || b.roomId}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Bed Type</span>
                                <span class="dv">${b.bedType || '—'}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Check-In</span>
                                <span class="dv">${formatDate(b.checkIn)}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Check-Out</span>
                                <span class="dv">${formatDate(b.checkOut)}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Duration</span>
                                <span class="dv">${nights} night${nights !== 1 ? 's' : ''}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Price/night</span>
                                <span class="dv">₹${pricePerNight?.toLocaleString('en-IN')}</span>
                            </div>
                        </div>
                    </div>

                    <!-- Amenities -->
                    ${b.amenities?.length ? `
                    <div class="detail-card">
                        <div class="detail-card__header"><h4>✅ Room Amenities</h4></div>
                        <div class="detail-card__body">
                            <div class="room-card__amenities" style="padding:0;">
                                ${b.amenities.map(a => `<span class="amenity-tag">${a.trim()}</span>`).join('')}
                            </div>
                        </div>
                    </div>` : ''}

                    <!-- Action Buttons -->
                    <div style="display:flex;gap:var(--sp-md);">
                        ${b.status === 'CONFIRMED' ? `
                        <button class="btn btn--danger"
                                onclick="DashboardModule.promptCancel('${escAttr(b.bookingId)}')">
                            ✕ Cancel Reservation
                        </button>` : ''}
                        <button class="btn btn--ghost"
                                onclick="App.navigateTo('dashboard')">
                            ← Back to My Bookings
                        </button>
                    </div>
                </div>

                <!-- Right: Payment Receipt -->
                <div>
                    <div class="receipt-card">
                        <div class="receipt-header">
                            <div class="receipt-title">🧾 Payment Receipt</div>
                            <div class="receipt-id">${b.bookingId}</div>
                        </div>
                        <div class="receipt-body">
                            <div class="detail-row">
                                <span class="dl">Payment Method</span>
                                <span class="dv">${formatPaymentMethod(b.paymentMethod)}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Payment Status</span>
                                <span class="dv">
                                    <span class="status-badge ${b.paymentStatus === 'PAID' ? 'status--confirmed' : 'status--cancelled'}">
                                        ${b.paymentStatus}
                                    </span>
                                </span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Transaction Ref</span>
                                <span class="dv" style="font-family:monospace;font-size:0.8rem;">${txnRef}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Room (${nights} nights)</span>
                                <span class="dv">₹${pricePerNight?.toLocaleString('en-IN')} × ${nights}</span>
                            </div>
                            <div class="detail-row">
                                <span class="dl">Taxes & Fees</span>
                                <span class="dv" style="color:var(--clr-text-3);">Included</span>
                            </div>
                            <div class="receipt-total">
                                <div class="total-label">Total Amount</div>
                                <div class="total-amount">₹${b.totalAmount?.toLocaleString('en-IN')}</div>
                            </div>

                            ${b.status === 'CANCELLED' ? `
                            <div style="
                                margin-top:var(--sp-lg);
                                background:rgba(239,68,68,0.08);
                                border:1px solid rgba(239,68,68,0.25);
                                border-radius:var(--radius-lg);
                                padding:var(--sp-md);
                                text-align:center;
                                color:#ef4444;
                                font-size:0.85rem;">
                                💸 Refund of ₹${b.totalAmount?.toLocaleString('en-IN')} initiated
                            </div>` : ''}
                        </div>
                    </div>
                </div>
            </div>
        `;
    }

    function bindDetailBack() {
        document.getElementById('detail-back-btn')?.addEventListener('click', () => {
            App.navigateTo('dashboard');
        });
    }

    // ─── Loading States ──────────────────────────────────────

    function showTableLoading() {
        const tbody = document.getElementById('bookings-tbody');
        tbody.innerHTML = Array(4).fill(0).map(() => `
            <tr>
                ${Array(9).fill(0).map(() => `<td><div class="skeleton" style="height:16px;border-radius:4px;"></div></td>`).join('')}
            </tr>
        `).join('');
        document.getElementById('bookings-table-wrapper').classList.remove('hidden');
        document.getElementById('dashboard-empty').classList.add('hidden');
    }

    function showTableError() {
        const tbody = document.getElementById('bookings-tbody');
        tbody.innerHTML = `
            <tr>
                <td colspan="9" style="text-align:center;padding:40px;color:var(--clr-text-3);">
                    ⚠️ Could not load bookings. Is Spring Boot running?
                </td>
            </tr>
        `;
    }

    // ─── Utilities ───────────────────────────────────────────

    function statusIcon(status) {
        const icons = { CONFIRMED: '✅', CANCELLED: '❌', COMPLETED: '🏁' };
        return icons[status] || '•';
    }

    function formatDate(dateStr) {
        if (!dateStr) return '—';
        const d = new Date(dateStr);
        return d.toLocaleDateString('en-IN', { day:'2-digit', month:'short', year:'numeric' });
    }

    function formatPaymentMethod(method) {
        const map = {
            CREDIT_CARD: '💳 Credit Card',
            DEBIT_CARD:  '🏦 Debit Card',
            UPI:         '📱 UPI',
            CASH:        '💵 Cash'
        };
        return map[method] || method;
    }

    function escHtml(s) {
        if (!s) return '';
        return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
    }

    function escAttr(s) {
        if (!s) return '';
        return String(s).replace(/'/g,"\\'");
    }

    // ─── Public API ─────────────────────────────────────────
    return {
        init,
        onEnter,
        viewBookingDetail,
        promptCancel,
        _load: loadBookings
    };

})();

// Make escHtml available for inline onclick in rooms.js too
function escHtml(s) {
    if (!s) return '';
    return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}
