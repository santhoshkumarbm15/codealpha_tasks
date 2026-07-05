/**
 * api.js — All API calls to Spring Boot backend
 * Base URL: http://localhost:8080/api
 */

const API_BASE = 'http://localhost:8080/api';

const Api = {

    // ─── ROOMS ─────────────────────────────────────────────

    /**
     * Fetch all rooms
     */
    async getAllRooms() {
        const res = await fetch(`${API_BASE}/rooms`);
        if (!res.ok) throw new Error('Failed to fetch rooms');
        return res.json();
    },

    /**
     * Fetch a single room by ID
     */
    async getRoomById(roomId) {
        const res = await fetch(`${API_BASE}/rooms/${roomId}`);
        if (!res.ok) throw new Error('Room not found');
        return res.json();
    },

    /**
     * Search rooms with filters
     * @param {Object} filters - { type, checkIn, checkOut, minPrice, maxPrice, guests }
     */
    async searchRooms(filters = {}) {
        const params = new URLSearchParams();
        if (filters.type)      params.set('type',      filters.type);
        if (filters.checkIn)   params.set('checkIn',   filters.checkIn);
        if (filters.checkOut)  params.set('checkOut',  filters.checkOut);
        if (filters.minPrice)  params.set('minPrice',  filters.minPrice);
        if (filters.maxPrice)  params.set('maxPrice',  filters.maxPrice);
        if (filters.guests)    params.set('guests',    filters.guests);

        const url = `${API_BASE}/rooms/search?${params.toString()}`;
        const res = await fetch(url);
        if (!res.ok) throw new Error('Search failed');
        return res.json();
    },

    /**
     * Fetch room statistics
     */
    async getRoomStats() {
        const res = await fetch(`${API_BASE}/rooms/stats`);
        if (!res.ok) throw new Error('Failed to fetch room stats');
        return res.json();
    },

    // ─── BOOKINGS ──────────────────────────────────────────

    /**
     * Create a new booking
     * @param {Object} data - booking payload
     */
    async createBooking(data) {
        const res = await fetch(`${API_BASE}/bookings`, {
            method:  'POST',
            headers: { 'Content-Type': 'application/json' },
            body:    JSON.stringify(data)
        });
        const json = await res.json();
        if (!res.ok) throw new Error(json.error || 'Booking failed');
        return json;
    },

    /**
     * Fetch all bookings (optionally by email)
     */
    async getAllBookings(email = '') {
        const url = email
            ? `${API_BASE}/bookings?email=${encodeURIComponent(email)}`
            : `${API_BASE}/bookings`;
        const res = await fetch(url);
        if (!res.ok) throw new Error('Failed to fetch bookings');
        return res.json();
    },

    /**
     * Fetch a single booking by ID
     */
    async getBookingById(bookingId) {
        const res = await fetch(`${API_BASE}/bookings/${encodeURIComponent(bookingId)}`);
        if (!res.ok) throw new Error('Booking not found');
        return res.json();
    },

    /**
     * Cancel a booking
     */
    async cancelBooking(bookingId) {
        const res = await fetch(`${API_BASE}/bookings/${encodeURIComponent(bookingId)}`, {
            method: 'DELETE'
        });
        const json = await res.json();
        if (!res.ok) throw new Error(json.error || 'Cancellation failed');
        return json;
    },

    /**
     * Fetch booking statistics
     */
    async getBookingStats() {
        const res = await fetch(`${API_BASE}/bookings/stats`);
        if (!res.ok) throw new Error('Failed to fetch booking stats');
        return res.json();
    }
};
