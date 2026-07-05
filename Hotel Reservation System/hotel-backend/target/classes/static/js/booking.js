/**
 * booking.js — Multi-step booking form and payment simulation
 */

const BookingModule = (() => {

    // ─── State ─────────────────────────────────────────────
    let currentRoom      = null;
    let currentStep      = 1;
    let selectedMethod   = 'CREDIT_CARD';
    let lastBooking      = null;

    // ─── Init ───────────────────────────────────────────────
    function init() {
        bindStepNav();
        bindPaymentMethods();
        bindCardFormatting();
        setMinDates();
    }

    /**
     * Called from room card "Book Now" button.
     * Loads room data and switches to booking view.
     */
    async function initBooking(roomId) {
        try {
            currentRoom = await Api.getRoomById(roomId);
            App.navigateTo('booking');
            resetForm();
            updateSidebar();
        } catch (err) {
            App.showToast('Failed to load room details. Please try again.', 'error');
        }
    }

    // ─── Step Navigation ────────────────────────────────────

    function bindStepNav() {
        document.getElementById('step1-next-btn')?.addEventListener('click', () => {
            if (validateStep1()) goToStep(2);
        });

        document.getElementById('step2-back-btn')?.addEventListener('click', () => goToStep(1));
        document.getElementById('step2-next-btn')?.addEventListener('click', () => {
            if (validateStep2()) { updateSidebar(); goToStep(3); }
        });

        document.getElementById('step3-back-btn')?.addEventListener('click', () => goToStep(2));
        document.getElementById('confirm-booking-btn')?.addEventListener('click', handlePayment);

        // Update sidebar total when dates change
        document.getElementById('b-checkin')?.addEventListener('change',  updateSidebar);
        document.getElementById('b-checkout')?.addEventListener('change', updateSidebar);
    }

    function goToStep(n) {
        currentStep = n;

        // Hide all steps
        document.querySelectorAll('.booking-step').forEach(el => el.classList.remove('active'));
        document.getElementById(`booking-step-${n}`)?.classList.add('active');

        // Update stepper indicators
        for (let i = 1; i <= 3; i++) {
            const ind = document.getElementById(`step-${i}-indicator`);
            ind?.classList.remove('active', 'done');
            if (i < n)      ind?.classList.add('done');
            else if (i === n) ind?.classList.add('active');
        }

        updateStaySummary();
    }

    // ─── Validation ─────────────────────────────────────────

    function validateStep1() {
        const name  = document.getElementById('b-name').value.trim();
        const email = document.getElementById('b-email').value.trim();
        const phone = document.getElementById('b-phone').value.trim();

        if (!name)  { shake('b-name');  App.showToast('Please enter your full name.', 'error'); return false; }
        if (!email || !email.includes('@')) {
            shake('b-email'); App.showToast('Please enter a valid email address.', 'error'); return false;
        }
        if (!phone || phone.length < 10) {
            shake('b-phone'); App.showToast('Please enter a valid phone number.', 'error'); return false;
        }
        return true;
    }

    function validateStep2() {
        const checkIn  = document.getElementById('b-checkin').value;
        const checkOut = document.getElementById('b-checkout').value;

        if (!checkIn)  { shake('b-checkin');  App.showToast('Please select a check-in date.', 'error');  return false; }
        if (!checkOut) { shake('b-checkout'); App.showToast('Please select a check-out date.', 'error'); return false; }

        const d1 = new Date(checkIn);
        const d2 = new Date(checkOut);

        if (d2 <= d1) {
            shake('b-checkout');
            App.showToast('Check-out must be after check-in.', 'error');
            return false;
        }

        const nights = Math.round((d2 - d1) / 86400000);
        if (nights < 1) {
            App.showToast('Minimum stay is 1 night.', 'error');
            return false;
        }

        return true;
    }

    // ─── Payment Methods ────────────────────────────────────

    function bindPaymentMethods() {
        document.querySelectorAll('.payment-method').forEach(btn => {
            btn.addEventListener('click', () => {
                document.querySelectorAll('.payment-method').forEach(b => b.classList.remove('active'));
                btn.classList.add('active');
                selectedMethod = btn.dataset.method;
                updatePaymentFields();
            });
        });
    }

    function updatePaymentFields() {
        const cardFields = document.getElementById('card-fields');
        const upiFields  = document.getElementById('upi-fields');
        const cashNotice = document.getElementById('cash-notice');

        cardFields?.classList.add('hidden');
        upiFields?.classList.add('hidden');
        cashNotice?.classList.add('hidden');

        if (selectedMethod === 'CREDIT_CARD' || selectedMethod === 'DEBIT_CARD') {
            cardFields?.classList.remove('hidden');
        } else if (selectedMethod === 'UPI') {
            upiFields?.classList.remove('hidden');
        } else if (selectedMethod === 'CASH') {
            cashNotice?.classList.remove('hidden');
        }
    }

    function bindCardFormatting() {
        const cardInput = document.getElementById('p-cardnum');
        if (cardInput) {
            cardInput.addEventListener('input', (e) => {
                let v = e.target.value.replace(/\D/g, '').slice(0, 16);
                e.target.value = v.replace(/(.{4})/g, '$1 ').trim();
            });
        }

        const expiryInput = document.getElementById('p-expiry');
        if (expiryInput) {
            expiryInput.addEventListener('input', (e) => {
                let v = e.target.value.replace(/\D/g, '').slice(0, 4);
                if (v.length > 2) v = v.slice(0,2) + '/' + v.slice(2);
                e.target.value = v;
            });
        }
    }

    // ─── Payment Handler ─────────────────────────────────────

    async function handlePayment() {
        if (!currentRoom) {
            App.showToast('No room selected. Please start over.', 'error');
            return;
        }

        // Show payment processing modal
        showPaymentModal();

        const payload = {
            guestName:     document.getElementById('b-name').value.trim(),
            email:         document.getElementById('b-email').value.trim(),
            phone:         document.getElementById('b-phone').value.trim(),
            roomId:        currentRoom.roomId,
            checkIn:       document.getElementById('b-checkin').value,
            checkOut:      document.getElementById('b-checkout').value,
            paymentMethod: selectedMethod
        };

        // Simulate payment processing delay (2s)
        await delay(2200);

        try {
            const booking = await Api.createBooking(payload);
            lastBooking = booking;

            // Show success
            showPaymentSuccess(booking);
        } catch (err) {
            hidePaymentModal();
            App.showToast(err.message || 'Booking failed. Please try again.', 'error');
        }
    }

    // ─── Modal Helpers ───────────────────────────────────────

    function showPaymentModal() {
        const overlay = document.getElementById('payment-modal');
        const processing = document.getElementById('payment-processing');
        const success    = document.getElementById('payment-success');

        processing?.classList.remove('hidden');
        success?.classList.add('hidden');
        overlay?.classList.remove('hidden');
    }

    function hidePaymentModal() {
        document.getElementById('payment-modal')?.classList.add('hidden');
    }

    function showPaymentSuccess(booking) {
        const processing = document.getElementById('payment-processing');
        const success    = document.getElementById('payment-success');

        processing?.classList.add('hidden');

        document.getElementById('payment-success-msg').textContent =
            `Booking ${booking.bookingId} confirmed for ${booking.guestName}!`;

        const details = document.getElementById('success-details');
        const nights  = booking.nights;
        details.innerHTML = `
            <div class="detail-row" style="border-bottom:1px solid var(--clr-border);padding:8px 0;">
                <span class="dl">Booking ID</span>
                <span class="dv" style="font-family:monospace">${booking.bookingId}</span>
            </div>
            <div class="detail-row" style="border-bottom:1px solid var(--clr-border);padding:8px 0;">
                <span class="dl">Room</span>
                <span class="dv">${booking.roomType} — Room ${booking.roomNumber}</span>
            </div>
            <div class="detail-row" style="border-bottom:1px solid var(--clr-border);padding:8px 0;">
                <span class="dl">Check-in / Check-out</span>
                <span class="dv">${booking.checkIn} → ${booking.checkOut}</span>
            </div>
            <div class="detail-row" style="padding:8px 0;">
                <span class="dl">Total Paid</span>
                <span class="dv" style="color:var(--clr-gold);font-size:1.1rem;">₹${booking.totalAmount.toLocaleString('en-IN')}</span>
            </div>
        `;

        success?.classList.remove('hidden');

        // Bind success modal buttons
        document.getElementById('view-booking-btn').onclick = () => {
            hidePaymentModal();
            DashboardModule.viewBookingDetail(booking.bookingId);
        };

        document.getElementById('back-home-btn').onclick = () => {
            hidePaymentModal();
            App.navigateTo('home');
        };
    }

    // ─── Sidebar & Summary ───────────────────────────────────

    function updateSidebar() {
        if (!currentRoom) return;

        const checkIn  = document.getElementById('b-checkin').value;
        const checkOut = document.getElementById('b-checkout').value;

        let nights = 0;
        let total  = 0;

        if (checkIn && checkOut) {
            const d1 = new Date(checkIn);
            const d2 = new Date(checkOut);
            if (d2 > d1) {
                nights = Math.round((d2 - d1) / 86400000);
                total  = nights * currentRoom.pricePerNight;
            }
        }

        const meta = { Standard: '🛏️', Deluxe: '✨', Suite: '👑' };

        document.getElementById('room-preview').innerHTML = `
            <div class="room-preview__emoji">${meta[currentRoom.type] || '🛏️'}</div>
            <div class="room-preview__type">
                <span class="room-card__type-badge badge--${currentRoom.type?.toLowerCase()}">${currentRoom.type}</span>
            </div>
            <div class="room-preview__details">
                <div class="preview-row">
                    <span class="label">Room</span>
                    <span class="value">Room ${currentRoom.roomNumber}</span>
                </div>
                <div class="preview-row">
                    <span class="label">Bed Type</span>
                    <span class="value">${currentRoom.bedType}</span>
                </div>
                <div class="preview-row">
                    <span class="label">Price/night</span>
                    <span class="value">₹${currentRoom.pricePerNight?.toLocaleString('en-IN')}</span>
                </div>
                <div class="preview-row">
                    <span class="label">Nights</span>
                    <span class="value">${nights || '—'}</span>
                </div>
                <div class="preview-row">
                    <span class="label">Check-in</span>
                    <span class="value">${checkIn || '—'}</span>
                </div>
                <div class="preview-row">
                    <span class="label">Check-out</span>
                    <span class="value">${checkOut || '—'}</span>
                </div>
                <div class="preview-row">
                    <span class="label">Total</span>
                    <span class="value value--total">${total ? '₹' + total.toLocaleString('en-IN') : '—'}</span>
                </div>
            </div>
        `;
    }

    function updateStaySummary() {
        const checkIn  = document.getElementById('b-checkin').value;
        const checkOut = document.getElementById('b-checkout').value;
        const summary  = document.getElementById('stay-summary');

        if (!checkIn || !checkOut) {
            summary.innerHTML = '<span style="color:var(--clr-text-3)">Select your dates above to see the summary.</span>';
            return;
        }

        const d1 = new Date(checkIn);
        const d2 = new Date(checkOut);
        if (d2 <= d1) {
            summary.innerHTML = '<span style="color:var(--clr-danger)">⚠️ Check-out must be after check-in.</span>';
            return;
        }

        const nights = Math.round((d2 - d1) / 86400000);
        const total  = currentRoom ? nights * currentRoom.pricePerNight : 0;

        summary.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                <span>📅 <strong>${nights}</strong> night${nights !== 1 ? 's' : ''} &nbsp;|&nbsp; ${checkIn} → ${checkOut}</span>
                ${total > 0 ? `<span style="font-size:1.1rem;font-weight:800;background:var(--grad-brand);-webkit-background-clip:text;-webkit-text-fill-color:transparent;background-clip:text;">₹${total.toLocaleString('en-IN')}</span>` : ''}
            </div>
        `;
    }

    // ─── Form Reset ──────────────────────────────────────────

    function resetForm() {
        currentStep    = 1;
        selectedMethod = 'CREDIT_CARD';

        goToStep(1);

        document.getElementById('b-name').value    = '';
        document.getElementById('b-email').value   = '';
        document.getElementById('b-phone').value   = '';
        document.getElementById('b-checkin').value = '';
        document.getElementById('b-checkout').value = '';

        // Reset payment method
        document.querySelectorAll('.payment-method').forEach(btn => {
            btn.classList.toggle('active', btn.dataset.method === 'CREDIT_CARD');
        });
        updatePaymentFields();

        document.getElementById('stay-summary').innerHTML =
            '<span style="color:var(--clr-text-3)">Select your dates above to see the summary.</span>';
    }

    function setMinDates() {
        const today = new Date().toISOString().split('T')[0];
        const checkinEl  = document.getElementById('b-checkin');
        const checkoutEl = document.getElementById('b-checkout');
        if (checkinEl)  checkinEl.min  = today;
        if (checkoutEl) checkoutEl.min = today;

        checkinEl?.addEventListener('change', () => {
            if (checkoutEl) checkoutEl.min = checkinEl.value || today;
        });
    }

    // ─── Utilities ───────────────────────────────────────────

    function shake(id) {
        const el = document.getElementById(id);
        if (!el) return;
        el.style.animation = 'none';
        el.offsetHeight;
        el.style.animation = 'shake 0.4s ease';
        el.style.borderColor = 'var(--clr-danger)';
        setTimeout(() => { el.style.borderColor = ''; el.style.animation = ''; }, 1000);
    }

    function delay(ms) { return new Promise(r => setTimeout(r, ms)); }

    // ─── Public API ─────────────────────────────────────────
    return {
        init,
        initBooking
    };

})();

// Add shake keyframe dynamically
const shakeStyle = document.createElement('style');
shakeStyle.textContent = `
@keyframes shake {
    0%, 100% { transform: translateX(0); }
    20%       { transform: translateX(-6px); }
    40%       { transform: translateX(6px); }
    60%       { transform: translateX(-4px); }
    80%       { transform: translateX(4px); }
}`;
document.head.appendChild(shakeStyle);
