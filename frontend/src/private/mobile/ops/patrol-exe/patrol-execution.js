import { navigateTo } from '../../../../navigation-handler.js';
import { displayAlert } from '../../../../shared/display-alert.js';
import { qs } from '../../../../shared/dom-utils.js';
import { el, fmtTime, api } from './patrol-common.js';   // misma ruta que usa patrol-dashboard.js

const PANEL_PATH = '/private/...';   // la misma ruta con la que se abre el panel desde el menú

function renderHeader(view) {
    qs('#runTitle').textContent = `${view.patrolName} · ${view.siteName}`;
    qs('#runProgress').textContent = `${view.marked} / ${view.total} puntos`;
}

function renderCheckpoints(view) {
    const box = qs('#runCheckpoints');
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
    const root = qs('.patrol-run-card');
    if (!root) return;

    qs('#backToPanel')?.addEventListener('click', () => navigateTo(PANEL_PATH));

    try {
        const view = await api('/current');            // 204 -> null
        if (!view) { navigateTo(PANEL_PATH); return; }  // no hay ronda en curso
        renderHeader(view);
        renderCheckpoints(view);
    } catch (err) {
        if (err.status !== 401) displayAlert('error', err.message, 4000);
    }
})();