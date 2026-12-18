import { fetchWithAuth } from '../../../../auth.js';
import { navigateTo } from '../../../../navigation-handler.js';
import loadGoogleMapsAPI from '../../../../shared/maps/googlemaps-loader.js';
import { initMap } from '../../../../shared/maps/init-map.js';
import { addAdvancedMarker } from '../../../../shared/maps/advanced-marker.js';
import { displayAlert } from '../../../../shared/display-alert.js';

let currentExecutionId = null;
let currentExecutionData = null;
let timerInterval = null;

const qs  = (s) => document.querySelector(s);
const alertSuccess = qs('.alert-success');
const alertError = qs('.alert-error');
const alertWarning = qs('.alert-warning');
const alertInfo = qs('.alert-info');

const state = { view: null, timer: null, ac: null };

function startTimer(startedAt, node) {
    if (!node) return;
    clearInterval(state.timer);
    const t0 = new Date(startedAt).getTime();
    state.timer = setInterval(() => {
        const s = Math.max(0, Math.floor((Date.now() - t0) / 1000));
        const hh = String(Math.floor(s / 3600)).padStart(2, '0');
        const mm = String(Math.floor((s % 3600) / 60)).padStart(2, '0');
        const ss = String(s % 60).padStart(2, '0');
        node.textContent = `⏱️ ${hh}:${mm}:${ss}`;
    }, 1000);
}

function renderHeader(view) {
    qs('#patrol-title').textContent = view.patrolName;
    qs('#patrol-location').textContent = `📍 ${view.siteName}`;
    qs('#progress-text').textContent = `${view.marked} / ${view.total} Puntos`;
    qs('#patrol-progress-bar').style.width =
        `${view.total ? Math.round((view.marked / view.total) * 100) : 0}%`;
    startTimer(view.startedAt, qs('#patrol-timer'));
}

function renderCheckpoints(view) {
    const box = qs('#patrol-timeline-container');
    box.replaceChildren();
    const firstPending = view.checkpoints.findIndex((p) => !p.arrivalTime);

    view.checkpoints.forEach((p, i) => {
        const done = !!p.arrivalTime;
        const active = i === firstPending;
        const item = el('div', `timeline-item ${done ? 'is-completed' : active ? 'is-active' : 'is-pending'}`);
        item.appendChild(el('div', 'timeline-badge', done ? '✓' : active ? '📍' : '○'));

        const card = el('div', 'timeline-card');
        const body = el('div', 'timeline-card__body');
        const head = el('div', 'timeline-card__header');
        head.appendChild(el('h6', null, p.name));
        if (done) head.appendChild(el('small', null, fmtTime(p.arrivalTime)));
        body.append(head, el('p', null, p.description || 'Sin descripción disponible.'));
        card.appendChild(body);
        item.appendChild(card);
        box.appendChild(item);
    });
}

(async function init() {
    const root = qs('.patrol-execution');
    if (!root) return;
    try {
        const view = await api('/current');          // 204 -> null
        if (!view) { navigateTo(PANEL_PATH); return; }  // sin ronda en curso, vuelve al panel
        state.view = view;
        renderHeader(view);
        renderCheckpoints(view);
    } catch (err) {
        if (err.status !== 401) displayAlert('error', err.message, 4000);
    }
})();