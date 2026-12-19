const DEMO_USER_ID = 'demo-user';

const state = {
    trains: [],
    passengers: [],
    bookings: [],
    activeSession: null,
    currentBookingId: null,
    progressTimer: null
};

document.addEventListener('DOMContentLoaded', async () => {
    document.getElementById('today-date').textContent = new Date().toLocaleDateString('en-IN', {
        weekday: 'short', day: '2-digit', month: 'short', year: 'numeric'
    });

    await refreshDashboard();

    const sessionId = new URLSearchParams(window.location.search).get('sessionId');
    if (sessionId) {
        await loadAndStartTerminalSession(sessionId);
    } else {
        await loadLatestTerminalSessionIntoHome();
    }
});

async function api(url, options = {}) {
    const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });
    if (res.status === 204) return null;
    const text = await res.text();
    const data = text ? JSON.parse(text) : null;
    if (!res.ok) {
        throw new Error((data && (data.message || data.error)) || 'Request failed');
    }
    return data;
}

function toast(message, isError = false) {
    const container = document.getElementById('toast-container');
    const el = document.createElement('div');
    el.className = 'toast' + (isError ? ' error' : '');
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => el.remove(), 3500);
}

function showView(viewName) {
    document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
    const target = document.getElementById('view-' + viewName);
    if (target) target.classList.add('active');

    document.querySelectorAll('.nav-btn').forEach(btn => {
        btn.classList.toggle('active', btn.dataset.view === viewName);
    });

    if (viewName === 'home') refreshDashboard();
    if (viewName === 'trains') loadTrainResultsPage();
    if (viewName === 'passenger-mgmt') loadPassengerManagement();
    if (viewName === 'bookings') loadBookingHistory();
}

function toggleNotificationDrawer() {
    document.getElementById('notif-dropdown').classList.toggle('hidden');
}

async function refreshDashboard() {
    try {
        const [wallet, passengers, trains, bookings] = await Promise.all([
            api(`/api/wallet/${DEMO_USER_ID}`),
            api('/api/passengers'),
            api('/api/trains'),
            api(`/api/bookings/user/${DEMO_USER_ID}`)
        ]);
        state.passengers = passengers || [];
        state.trains = trains || [];
        state.bookings = bookings || [];

        document.getElementById('wallet-balance').textContent =
            `₹${Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`;

        const total = state.bookings.length;
        const success = state.bookings.filter(b => b.status === 'CONFIRMED').length;
        const failed = state.bookings.filter(b => b.status === 'FAILED').length;

        document.getElementById('stat-total-bookings').textContent = total;
        document.getElementById('stat-success-bookings').textContent = success;
        document.getElementById('stat-failed-bookings').textContent = failed;
        document.getElementById('stat-passengers').textContent = state.passengers.length;

        renderRecentBookingCard();
        await refreshNotificationBell();
    } catch (err) {
        console.error(err);
    }
}

function renderRecentBookingCard() {
    const el = document.getElementById('recent-booking-card');
    if (!state.bookings.length) {
        el.innerHTML = `<p class="muted">No demo bookings yet. Enter details in your terminal to start automated booking.</p>`;
        return;
    }
    const latest = state.bookings[0];
    const badgeCls = latest.status === 'CONFIRMED' ? 'badge-confirmed'
        : (latest.status === 'PROCESSING' ? 'badge-processing' : 'badge-cancelled');
    el.innerHTML = `
        <div class="pax-item" style="flex-direction:column; align-items:stretch;">
            <div class="card-header-row" style="margin-bottom:6px;">
                <strong>${escapeHtml(latest.bookingReference)}</strong>
                <span class="badge ${badgeCls}">${latest.status}</span>
            </div>
            <div style="font-weight:600; color:var(--navy);">${escapeHtml(latest.trainNumber || '-')} ${escapeHtml(latest.trainName || '')}</div>
            <div class="muted">${escapeHtml(latest.source)} → ${escapeHtml(latest.destination)} • ${escapeHtml(latest.journeyDate)}</div>
            <div class="card-header-row" style="margin:10px 0 0; align-items:center;">
                <strong>₹${Number(latest.totalFare || 0).toFixed(2)}</strong>
                <button class="btn btn-sm btn-primary" onclick="openConfirmation('${latest.id}')">View Ticket</button>
            </div>
        </div>
    `;
}

async function refreshNotificationBell() {
    if (!state.bookings.length) {
        document.getElementById('notif-count-badge').textContent = '0';
        return;
    }
    try {
        const latestBooking = state.bookings[0];
        const notifs = await api(`/api/notifications/${latestBooking.id}`);
        document.getElementById('notif-count-badge').textContent = (notifs || []).length;
        const listEl = document.getElementById('notif-dropdown-list');
        listEl.innerHTML = (notifs && notifs.length)
            ? notifs.map(n => `
                <div class="notif-item">
                    <strong>${n.channel} • ${n.event}</strong> (${n.status})
                    <div class="muted">${escapeHtml(n.message)}</div>
                </div>
            `).join('')
            : '<p class="muted">No notifications recorded.</p>';
    } catch (e) {
        console.error(e);
    }
}

async function loadLatestTerminalSessionIntoHome() {
    try {
        const session = await api('/api/terminal-sessions/latest');
        if (session && session.bookingRequest) {
            state.activeSession = session;
            populateHomeFromSession(session);
        }
    } catch (e) {
        // No terminal session yet
    }
}

function populateHomeFromSession(session) {
    const req = session.bookingRequest;
    document.getElementById('home-session-badge').textContent = session.sessionId;
    document.getElementById('disp-from').textContent = req.source;
    document.getElementById('disp-to').textContent = req.destination;
    document.getElementById('disp-date').textContent = req.journeyDate;
    document.getElementById('disp-class').textContent = req.travelClass;
    document.getElementById('disp-quota').textContent = req.quota;
    document.getElementById('disp-pax-count').textContent = (req.passengers || []).length;

    const paxContainer = document.getElementById('home-passenger-cards');
    paxContainer.innerHTML = (req.passengers || []).map((p, idx) => `
        <div class="pax-card">
            <div class="card-header-row" style="margin-bottom:6px;">
                <strong>${idx + 1}. ${escapeHtml(p.fullName)}</strong>
                <span class="rel-pill">${escapeHtml(p.relationship || 'Terminal')}</span>
            </div>
            <div class="muted">Age: ${p.age} • ${p.gender} • Berth: ${p.berthPreference}</div>
        </div>
    `).join('');
}

async function loadAndStartTerminalSession(sessionId) {
    try {
        const session = await api(`/api/terminal-sessions/${encodeURIComponent(sessionId)}`);
        state.activeSession = session;
        populateHomeFromSession(session);

        const req = session.bookingRequest;
        document.getElementById('prog-session-id').textContent = session.sessionId;
        document.getElementById('prog-from').textContent = req.source;
        document.getElementById('prog-to').textContent = req.destination;
        document.getElementById('prog-date').textContent = req.journeyDate;
        document.getElementById('prog-class').textContent = req.travelClass;
        document.getElementById('prog-quota').textContent = req.quota;
        document.getElementById('prog-pax-count').textContent = (req.passengers || []).length;

        if (session.selectedTrainNumber) {
            document.getElementById('prog-trains-preview').innerHTML = `
                <div class="pax-item" style="border:2px solid var(--royal); background:#eff6ff;">
                    <div>
                        <strong>${escapeHtml(session.selectedTrainNumber)} ${escapeHtml(session.selectedTrainName || '')}</strong>
                        <span class="auto-selected-pill">TERMINAL SELECTED</span>
                        <div class="muted">${escapeHtml(session.departureTime || '')} → ${escapeHtml(session.arrivalTime || '')} (${escapeHtml(session.duration || '')})</div>
                        <div class="muted">${escapeHtml(session.dataSource || '')}</div>
                    </div>
                </div>
            `;
        }

        document.getElementById('prog-passenger-cards').innerHTML = (req.passengers || []).map((p, idx) => `
            <div class="pax-item">
                <div>
                    <strong>${idx + 1}. ${escapeHtml(p.fullName)}</strong>
                    <div class="muted">${p.age} yrs • ${p.gender} • ${p.berthPreference}</div>
                </div>
                <span class="rel-pill">${escapeHtml(p.relationship || 'Selected')}</span>
            </div>
        `).join('');

        await loadProgressTrainsPreview(req);

        document.getElementById('progress-error-box').classList.add('hidden');
        document.getElementById('progress-actions').classList.add('hidden');
        showView('progress');

        // Brief pause so user sees the terminal-populated journey & passengers before steps advance
        await new Promise(resolve => setTimeout(resolve, 900));

        const booking = await api(`/api/terminal-sessions/${encodeURIComponent(sessionId)}/start`, {
            method: 'POST'
        });
        state.currentBookingId = booking.id;
        pollBookingProgress(booking.id);
    } catch (err) {
        toast('Failed to load terminal session: ' + err.message, true);
    }
}

async function loadProgressTrainsPreview(req, selectedTrainId = null) {
    try {
        const trains = await api('/api/trains/search', {
            method: 'POST',
            body: JSON.stringify({
                source: req.source,
                destination: req.destination,
                journeyDate: req.journeyDate,
                travelClass: req.travelClass,
                quota: req.quota,
                passengerCount: (req.passengers || []).length || 1
            })
        });
        const previewEl = document.getElementById('prog-trains-preview');
        if (!trains || !trains.length) {
            previewEl.innerHTML = `<p class="muted">No matching trains found on ${escapeHtml(req.source)} → ${escapeHtml(req.destination)}.</p>`;
            return;
        }
        const highlightId = selectedTrainId || req.preferredTrainId || trains[0].id;
        previewEl.innerHTML = trains.map(t => {
            const isSel = t.id === highlightId;
            const seats = t.seatsByClass[req.travelClass] ?? 0;
            const fare = t.fareByClass[req.travelClass] ?? 0;
            return `
                <div class="pax-item" style="${isSel ? 'border:2px solid var(--royal); background:#eff6ff;' : ''}">
                    <div>
                        <strong>${t.trainNumber} ${escapeHtml(t.trainName)}</strong>
                        ${isSel ? '<span class="auto-selected-pill">SELECTED</span>' : ''}
                        <div class="muted">${t.departureTime} → ${t.arrivalTime} (${t.duration}) • ${seats <= 0 ? 'FULL' : seats + ' seats'}</div>
                    </div>
                    <strong>₹${fare}</strong>
                </div>
            `;
        }).join('');
    } catch (e) {
        console.error(e);
    }
}

function pollBookingProgress(bookingId) {
    if (state.progressTimer) clearInterval(state.progressTimer);
    const fetchAndRender = async () => {
        try {
            const prog = await api(`/api/bookings/${bookingId}/progress`);
            const badge = document.getElementById('progress-ref-badge');
            badge.textContent = `${prog.bookingReference} • ${prog.status}`;
            badge.className = 'badge ' + (
                prog.status === 'CONFIRMED' ? 'badge-confirmed' :
                prog.status === 'FAILED' ? 'badge-failed' : 'badge-processing'
            );

            const steps = prog.steps || [];
            const completedCount = steps.filter(s => s.status === 'COMPLETED').length;
            const pct = steps.length ? Math.max(5, Math.round((completedCount / steps.length) * 100)) : 5;
            document.getElementById('overall-progress-bar').style.width = pct + '%';

            document.getElementById('progress-steps-list').innerHTML = steps.map(s => `
                <div class="step-row ${s.status}">
                    <div class="step-dot">${s.status === 'COMPLETED' ? '✓' : (s.status === 'FAILED' ? '!' : (s.status === 'IN_PROGRESS' ? '↻' : s.stepNumber))}</div>
                    <div>
                        <strong>${s.stepNumber}. ${escapeHtml(s.label)}</strong>
                        <div class="muted">${escapeHtml(s.detail || '')}</div>
                    </div>
                </div>
            `).join('');

            if (prog.status === 'CONFIRMED' || prog.status === 'FAILED') {
                clearInterval(state.progressTimer);
                state.progressTimer = null;
                await refreshDashboard();
                const fullBooking = await api(`/api/bookings/${bookingId}`);
                if (state.activeSession && state.activeSession.bookingRequest) {
                    await loadProgressTrainsPreview(state.activeSession.bookingRequest, fullBooking.trainId);
                }
                if (prog.status === 'FAILED') {
                    const errBox = document.getElementById('progress-error-box');
                    errBox.textContent = 'Booking Failed: ' + prog.failureReason;
                    errBox.classList.remove('hidden');
                }
                document.getElementById('progress-actions').classList.remove('hidden');
            }
        } catch (err) {
            clearInterval(state.progressTimer);
        }
    };
    fetchAndRender();
    state.progressTimer = setInterval(fetchAndRender, 400);
}

async function viewCurrentConfirmation() {
    if (state.currentBookingId) {
        await openConfirmation(state.currentBookingId);
    }
}

async function openConfirmation(bookingId) {
    try {
        const [b, transactions, notifications] = await Promise.all([
            api(`/api/bookings/${bookingId}`),
            api(`/api/transactions/${bookingId}`),
            api(`/api/notifications/${bookingId}`)
        ]);
        document.getElementById('conf-ref').textContent = b.bookingReference;
        const st = document.getElementById('conf-status');
        st.textContent = b.status;
        st.className = 'badge ' + (b.status === 'CONFIRMED' ? 'badge-confirmed' : 'badge-cancelled');

        document.getElementById('conf-from').textContent = b.source;
        document.getElementById('conf-to').textContent = b.destination;

        document.getElementById('conf-details').innerHTML = `
            <div class="detail-box"><span>Train</span><strong>${b.trainNumber || '-'} ${escapeHtml(b.trainName || '')}</strong></div>
            <div class="detail-box"><span>Journey Date</span><strong>${b.journeyDate}</strong></div>
            <div class="detail-box"><span>Class / Quota</span><strong>${b.travelClass} / ${b.quota}</strong></div>
            <div class="detail-box"><span>Total Demo Fare</span><strong>₹${Number(b.totalFare).toFixed(2)}</strong></div>
            <div class="detail-box"><span>Booking Status</span><strong>${b.status}</strong></div>
            <div class="detail-box"><span>Passengers</span><strong>${(b.passengers || []).length}</strong></div>
        `;

        document.getElementById('conf-passengers').innerHTML = `
            <table>
                <thead><tr><th>#</th><th>Name</th><th>Age</th><th>Gender</th><th>Berth / Seat</th></tr></thead>
                <tbody>
                    ${(b.passengers || []).map((p, i) => `
                        <tr>
                            <td>${i + 1}</td>
                            <td>${escapeHtml(p.fullName)}</td>
                            <td>${p.age}</td>
                            <td>${p.gender}</td>
                            <td>${p.assignedCoachSeat || '-'} (${p.berthPreference})</td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        `;

        document.getElementById('conf-payment').innerHTML = (transactions && transactions.length)
            ? transactions.map(tx => `
                <div class="pax-item">
                    <div><strong>${tx.type}</strong><div class="muted">${escapeHtml(tx.description)}</div></div>
                    <span class="badge ${tx.status === 'SUCCESS' ? 'badge-confirmed' : 'badge-failed'}">₹${tx.amount} • ${tx.status}</span>
                </div>
            `).join('')
            : '<p class="muted">No payment transactions recorded.</p>';

        document.getElementById('conf-notifications').innerHTML = (notifications && notifications.length)
            ? notifications.map(n => `
                <div class="pax-item">
                    <strong>${n.channel} (${n.event})</strong>
                    <span class="badge badge-processing">${n.status}</span>
                </div>
            `).join('')
            : '<p class="muted">No notification logs recorded.</p>';

        document.getElementById('conf-pdf-link').href = `/api/bookings/${b.id}/ticket`;
        showView('confirmation');
    } catch (err) {
        toast(err.message, true);
    }
}

async function loadTrainResultsPage() {
    try {
        let trains = [];
        let req = state.activeSession ? state.activeSession.bookingRequest : null;
        if (req) {
            trains = await api('/api/trains/search', {
                method: 'POST',
                body: JSON.stringify({
                    source: req.source,
                    destination: req.destination,
                    journeyDate: req.journeyDate,
                    travelClass: req.travelClass,
                    quota: req.quota,
                    passengerCount: (req.passengers || []).length || 1
                })
            });
            document.getElementById('train-search-summary').textContent =
                `${req.source} → ${req.destination} | ${req.journeyDate} | Class: ${req.travelClass} | Quota: ${req.quota}`;
        } else {
            trains = await api('/api/trains');
            document.getElementById('train-search-summary').textContent = 'Showing all available demo trains in MongoDB';
        }
        renderTrainResults(trains, req);
    } catch (err) {
        toast(err.message, true);
    }
}

function renderTrainResults(trains, req) {
    const container = document.getElementById('train-results-list');
    if (!trains || !trains.length) {
        container.innerHTML = `<div class="card"><h3>No matching demo trains found</h3></div>`;
        return;
    }
    const highlightId = req && req.preferredTrainId ? req.preferredTrainId : null;
    const targetClass = req ? req.travelClass : null;
    const needed = req && req.passengers ? req.passengers.length : 1;

    container.innerHTML = trains.map(t => {
        const cls = (targetClass && t.fareByClass[targetClass]) ? targetClass : Object.keys(t.fareByClass)[0];
        const baseFare = t.fareByClass[cls] || 0;
        const seats = t.seatsByClass[cls] ?? 0;
        const isSel = highlightId && t.id === highlightId;

        let seatClass = 'seats-available';
        let seatText = `AVAILABLE (${seats} seats)`;
        if (seats <= 0) {
            seatClass = 'seats-full';
            seatText = 'FULL (0 seats)';
        } else if (seats < needed) {
            seatClass = 'seats-limited';
            seatText = `LIMITED (${seats} left, need ${needed})`;
        }

        const classPills = Object.keys(t.fareByClass).map(c => {
            const cSeats = t.seatsByClass[c] ?? 0;
            const cFare = t.fareByClass[c] ?? 0;
            return `<span class="class-pill ${cSeats <= 0 ? 'full' : ''}">${c}: ₹${cFare} • ${cSeats <= 0 ? 'FULL' : cSeats + ' seats'}</span>`;
        }).join('');

        return `
            <div class="train-card ${isSel ? 'selected-train' : ''}">
                <div>
                    <div class="train-title">
                        <span class="train-num">${t.trainNumber}</span>${escapeHtml(t.trainName)}
                        ${isSel ? '<span class="auto-selected-pill">AUTO-SELECTED</span>' : ''}
                    </div>
                    <p class="muted">${escapeHtml(t.source)} → ${escapeHtml(t.destination)}</p>
                    <div class="train-times">
                        <span>Dep: ${t.departureTime}</span>
                        <span class="train-duration">${t.duration}</span>
                        <span>Arr: ${t.arrivalTime}</span>
                    </div>
                    <div class="class-pills">${classPills}</div>
                </div>
                <div class="train-right">
                    <div class="fare-tag">₹${baseFare.toFixed(0)} <small class="muted">(${cls})</small></div>
                    <div class="seats-tag ${seatClass}">${seatText}</div>
                </div>
            </div>
        `;
    }).join('');
}

async function loadBookingHistory() {
    try {
        const bookings = await api(`/api/bookings/user/${DEMO_USER_ID}`);
        state.bookings = bookings || [];
        const container = document.getElementById('bookings-history-list');
        if (!state.bookings.length) {
            container.innerHTML = `<div class="card"><p class="muted">No demo bookings yet. Enter booking details in your terminal to create one.</p></div>`;
            return;
        }
        container.innerHTML = state.bookings.map(b => `
            <div class="train-card">
                <div>
                    <div class="train-title">
                        <span class="train-num">${b.bookingReference}</span>
                        ${b.trainNumber || ''} ${escapeHtml(b.trainName || 'Pending Train')}
                    </div>
                    <p class="muted">${escapeHtml(b.source)} → ${escapeHtml(b.destination)} • ${b.journeyDate} • ${b.travelClass} (${(b.passengers || []).length} pax)</p>
                </div>
                <div class="train-right">
                    <span class="badge ${b.status === 'CONFIRMED' ? 'badge-confirmed' : (b.status === 'PROCESSING' ? 'badge-processing' : 'badge-cancelled')}">${b.status}</span>
                    <strong>₹${Number(b.totalFare).toFixed(2)}</strong>
                    <div class="btn-group">
                        <button class="btn btn-sm btn-primary" onclick="openConfirmation('${b.id}')">View Ticket</button>
                        ${b.status === 'CONFIRMED' ? `<button class="btn btn-sm btn-danger" onclick="cancelDemoBooking('${b.id}')">Cancel Demo Booking</button>` : ''}
                    </div>
                </div>
            </div>
        `).join('');
    } catch (err) {
        toast(err.message, true);
    }
}

async function cancelDemoBooking(bookingId) {
    try {
        await api(`/api/bookings/${bookingId}/cancel`, { method: 'POST' });
        toast('Demo booking cancelled. Seats restored & wallet refunded.');
        await Promise.all([loadBookingHistory(), refreshDashboard()]);
    } catch (err) {
        toast(err.message, true);
    }
}

async function loadPassengerManagement() {
    try {
        const search = document.getElementById('mgmt-pax-search').value || '';
        const list = await api('/api/passengers' + (search ? `?search=${encodeURIComponent(search)}` : ''));
        state.passengers = list || [];
        const container = document.getElementById('mgmt-passenger-list');
        if (!state.passengers.length) {
            container.innerHTML = `<p class="muted">No passenger profiles found.</p>`;
            return;
        }
        container.innerHTML = state.passengers.map(p => `
            <div class="pax-card">
                <div class="card-header-row" style="margin-bottom:6px;">
                    <strong>${escapeHtml(p.fullName)}</strong>
                    <span class="rel-pill">${escapeHtml(p.relationship || 'Profile')}</span>
                </div>
                <p class="muted">Age: ${p.age} • ${p.gender}<br>Berth: ${p.berthPreference}</p>
                <div class="btn-group">
                    <button class="btn btn-sm btn-outline" onclick="openPassengerModal('${p.id}')">Edit</button>
                    <button class="btn btn-sm btn-danger" onclick="deletePassenger('${p.id}')">Delete</button>
                </div>
            </div>
        `).join('');
    } catch (err) {
        toast(err.message, true);
    }
}

function openPassengerModal(id = null) {
    document.getElementById('passenger-form').reset();
    document.getElementById('pax-id').value = id || '';
    document.getElementById('modal-title').textContent = id ? 'Edit Passenger Profile' : 'Add Passenger Profile';
    if (id) {
        const p = state.passengers.find(x => x.id === id);
        if (p) {
            document.getElementById('pax-name').value = p.fullName;
            document.getElementById('pax-age').value = p.age;
            document.getElementById('pax-gender').value = p.gender;
            document.getElementById('pax-berth').value = p.berthPreference;
            document.getElementById('pax-rel').value = p.relationship || '';
            document.getElementById('pax-contact').value = p.contactInfo || '';
        }
    }
    document.getElementById('passenger-modal').classList.remove('hidden');
}

function closePassengerModal() {
    document.getElementById('passenger-modal').classList.add('hidden');
}

async function savePassengerModal(e) {
    e.preventDefault();
    const id = document.getElementById('pax-id').value;
    const payload = {
        fullName: document.getElementById('pax-name').value.trim(),
        age: parseInt(document.getElementById('pax-age').value, 10),
        gender: document.getElementById('pax-gender').value,
        berthPreference: document.getElementById('pax-berth').value,
        relationship: document.getElementById('pax-rel').value.trim() || 'Other',
        contactInfo: document.getElementById('pax-contact').value.trim()
    };

    try {
        if (id) {
            await api(`/api/passengers/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            toast('Passenger profile updated.');
        } else {
            await api('/api/passengers', { method: 'POST', body: JSON.stringify(payload) });
            toast('Passenger profile saved to MongoDB.');
        }
        closePassengerModal();
        await Promise.all([loadPassengerManagement(), refreshDashboard()]);
    } catch (err) {
        toast(err.message, true);
    }
}

async function deletePassenger(id) {
    try {
        await api(`/api/passengers/${id}`, { method: 'DELETE' });
        toast('Passenger profile deleted.');
        await Promise.all([loadPassengerManagement(), refreshDashboard()]);
    } catch (err) {
        toast(err.message, true);
    }
}

function escapeHtml(str) {
    return String(str || '').replace(/[&<>"']/g, s => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[s]));
}
