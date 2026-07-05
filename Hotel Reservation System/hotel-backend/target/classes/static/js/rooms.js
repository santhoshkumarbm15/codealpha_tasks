/**
 * rooms.js — Room listing, search, filtering, and rendering
 */

const RoomsModule = (() => {

    // ─── State ─────────────────────────────────────────────
    let allRooms    = [];
    let filtered    = [];
    let sortMode    = 'default';
    let pendingType = '';   // passed from home page category buttons

    // ─── Room Type Emojis & Colors ─────────────────────────
    const TYPE_META = {
        Standard: { emoji: '🛏️', thumbClass: 'room-card__thumb--standard', badgeClass: 'badge--standard' },
        Deluxe:   { emoji: '✨', thumbClass: 'room-card__thumb--deluxe',   badgeClass: 'badge--deluxe'   },
        Suite:    { emoji: '👑', thumbClass: 'room-card__thumb--suite',     badgeClass: 'badge--suite'    }
    };

    // ─── Init ───────────────────────────────────────────────
    function init() {
        bindFilterEvents();
        bindSortEvent();
    }

    // Called when rooms view becomes active
    function onEnter(params = {}) {
        pendingType = params.type || '';

        // Pre-fill filter if type was passed from home page
        if (pendingType) {
            document.getElementById('f-type').value = pendingType;
        }

        // Pre-fill dates if passed from home search
        if (params.checkIn)  document.getElementById('f-checkin').value  = params.checkIn;
        if (params.checkOut) document.getElementById('f-checkout').value = params.checkOut;
        if (params.guests)   document.getElementById('f-guests').value   = params.guests;

        loadRooms();
    }

    // ─── Load & Render ──────────────────────────────────────

    async function loadRooms() {
        showSkeletons();

        try {
            const filters = readFilters();
            const hasFilters = Object.values(filters).some(v => v);

            allRooms = hasFilters
                ? await Api.searchRooms(filters)
                : await Api.getAllRooms();

            filtered = [...allRooms];
            applySort();
            renderRooms();
        } catch (err) {
            console.error('Failed to load rooms:', err);
            showError('Could not connect to the backend. Please ensure Spring Boot is running on port 8080.');
        }
    }

    function renderRooms() {
        const grid   = document.getElementById('rooms-grid');
        const empty  = document.getElementById('rooms-empty');
        const count  = document.getElementById('rooms-count-label');

        grid.innerHTML = '';

        const availableRooms = filtered.filter(r => r.available);

        count.textContent = `${availableRooms.length} room${availableRooms.length !== 1 ? 's' : ''} available`;

        if (availableRooms.length === 0) {
            empty.classList.remove('hidden');
            return;
        }

        empty.classList.add('hidden');

        availableRooms.forEach((room, idx) => {
            const card = createRoomCard(room);
            card.style.animationDelay = `${idx * 0.05}s`;
            grid.appendChild(card);
        });
    }

    function createRoomCard(room) {
        const meta = TYPE_META[room.type] || TYPE_META.Standard;
        const maxAmenities = 4;
        const visibleAmenities = (room.amenities || []).slice(0, maxAmenities);
        const extraCount = (room.amenities || []).length - maxAmenities;

        const card = document.createElement('div');
        card.className = 'room-card';
        card.innerHTML = `
            <div class="room-card__thumb ${meta.thumbClass}">
                <span>${meta.emoji}</span>
                <span class="room-card__type-badge ${meta.badgeClass}">${room.type}</span>
                <span class="available-badge ${room.available ? 'avail-yes' : 'avail-no'}">
                    ${room.available ? '✓ Available' : '✗ Booked'}
                </span>
            </div>
            <div class="room-card__body">
                <div class="room-card__header">
                    <div class="room-card__number">Room ${room.roomNumber}</div>
                    <div class="room-card__price">
                        ₹${room.pricePerNight.toLocaleString('en-IN')}<span>/night</span>
                    </div>
                </div>
                <div class="room-card__meta">
                    <span class="meta-tag">Floor ${room.floor}</span>
                    <span class="meta-tag">🛏 ${room.bedType}</span>
                    <span class="meta-tag">👥 Max ${room.maxGuests}</span>
                </div>
                <p class="room-card__desc">${room.description}</p>
                <div class="room-card__amenities">
                    ${visibleAmenities.map(a => `<span class="amenity-tag">${a.trim()}</span>`).join('')}
                    ${extraCount > 0 ? `<span class="amenity-tag">+${extraCount} more</span>` : ''}
                </div>
                <div class="room-card__actions">
                    <button class="btn btn--primary btn--sm" 
                            id="book-btn-${room.roomId}"
                            onclick="BookingModule.initBooking('${room.roomId}')"
                            ${!room.available ? 'disabled style="opacity:0.4;cursor:not-allowed;"' : ''}>
                        ${room.available ? '📅 Book Now' : 'Unavailable'}
                    </button>
                    <button class="btn btn--ghost btn--sm"
                            onclick="RoomsModule.showDetails('${room.roomId}')">
                        Details
                    </button>
                </div>
            </div>
        `;
        return card;
    }

    // ─── Filter & Sort ──────────────────────────────────────

    function readFilters() {
        return {
            type:     document.getElementById('f-type').value,
            checkIn:  document.getElementById('f-checkin').value,
            checkOut: document.getElementById('f-checkout').value,
            minPrice: document.getElementById('f-minprice').value,
            maxPrice: document.getElementById('f-maxprice').value,
            guests:   document.getElementById('f-guests').value
        };
    }

    function applySort() {
        const mode = document.getElementById('sort-rooms')?.value || 'default';
        switch (mode) {
            case 'price-asc':
                filtered.sort((a, b) => a.pricePerNight - b.pricePerNight);
                break;
            case 'price-desc':
                filtered.sort((a, b) => b.pricePerNight - a.pricePerNight);
                break;
            case 'type':
                const order = { Standard: 0, Deluxe: 1, Suite: 2 };
                filtered.sort((a, b) => (order[a.type] || 0) - (order[b.type] || 0));
                break;
            default:
                break;
        }
    }

    function bindFilterEvents() {
        document.getElementById('apply-filters-btn')?.addEventListener('click', loadRooms);

        document.getElementById('clear-filters-btn')?.addEventListener('click', () => {
            document.getElementById('f-type').value     = '';
            document.getElementById('f-checkin').value  = '';
            document.getElementById('f-checkout').value = '';
            document.getElementById('f-minprice').value = '';
            document.getElementById('f-maxprice').value = '';
            document.getElementById('f-guests').value   = '';
            loadRooms();
        });

        document.getElementById('rooms-reset-btn')?.addEventListener('click', () => {
            document.getElementById('clear-filters-btn').click();
        });
    }

    function bindSortEvent() {
        document.getElementById('sort-rooms')?.addEventListener('change', () => {
            filtered = [...allRooms.filter(r => r.available)];
            applySort();
            renderRooms();
        });
    }

    // ─── Skeleton Loading ───────────────────────────────────

    function showSkeletons() {
        const grid = document.getElementById('rooms-grid');
        grid.innerHTML = Array(6).fill(0).map(() => `
            <div class="skeleton-card">
                <div class="skeleton" style="height:180px;"></div>
                <div style="padding:20px;display:flex;flex-direction:column;gap:12px;">
                    <div class="skeleton" style="height:20px;width:60%;"></div>
                    <div class="skeleton" style="height:14px;width:80%;"></div>
                    <div class="skeleton" style="height:14px;width:90%;"></div>
                    <div class="skeleton" style="height:36px;border-radius:8px;"></div>
                </div>
            </div>
        `).join('');
    }

    function showError(msg) {
        const grid = document.getElementById('rooms-grid');
        grid.innerHTML = `
            <div style="grid-column:1/-1;text-align:center;padding:60px 20px;">
                <div style="font-size:3rem;margin-bottom:16px;">⚠️</div>
                <h3 style="margin-bottom:8px;">Connection Error</h3>
                <p style="color:var(--clr-text-2);max-width:400px;margin:0 auto 24px;">${msg}</p>
                <button class="btn btn--primary" onclick="RoomsModule._reload()">Retry</button>
            </div>
        `;
    }

    // ─── Room Detail (mini modal or info) ───────────────────

    function showDetails(roomId) {
        const room = allRooms.find(r => r.roomId === roomId);
        if (!room) return;

        App.showToast(`Room ${room.roomNumber} — ${room.type} | ₹${room.pricePerNight.toLocaleString('en-IN')}/night | ${room.bedType} bed | Max ${room.maxGuests} guests`, 'info');
    }

    // ─── Public API ─────────────────────────────────────────
    return {
        init,
        onEnter,
        showDetails,
        _reload: loadRooms
    };

})();
