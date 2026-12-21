import { fetchWithAuth } from '../../../auth.js';
import { navigateTo } from '../../../navigation-handler.js';
import { qs } from '../../../shared/dom-utils.js';
import { el, fmtTime } from '../../mobile/ops/patrol-exe/patrol-common.js';
import { createPatrolMap } from '../../mobile/ops/patrol-exe/patrol-map.js';

const state = { map: null };

const fmtDate = (iso) => {
    if (!iso) return '—';
    const d = new Date(`${iso}T00:00:00`);
    return d.toLocaleDateString('es-CL', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
};
const fmtHour = (t) => (t ? String(t).slice(0, 5) : '—');

async function loadDetail() {
    const id = qs('#patrolPlannedExternalId').value;
    const r = await fetchWithAuth(`/api/patrols-planned/${id}`, {
        headers: { Accept: 'application/json' },
    });
    if (!r.ok) throw new Error(`No se pudo cargar la ronda (HTTP ${r.status})`);
    return r.json();
}

const cap = (s) => s.charAt(0).toUpperCase() + s.slice(1);

function renderHeader(d) {
    qs('#ppTitle').textContent = d.patrolName;
    qs('#ppSub').textContent = `${cap(fmtDate(d.plannedDate))}, ${fmtHour(d.startTime)} · ${d.siteName}`;
}

function renderSummary(d) {
    const box = qs('#ppSummary');
    box.replaceChildren();
    const metrics = [
        ['Fecha', fmtDate(d.plannedDate)],
        ['Hora', fmtHour(d.startTime)],
        ['Sitio', d.siteName],
        ['Puntos de control', String(d.checkpoints?.length ?? 0)],
    ];
    metrics.forEach(([label, value]) => {
        const m = el('div', 'pp-metric');
        m.append(el('small', null, label), el('strong', null, value));
        box.appendChild(m);
    });
}

function renderTimeline(points = []) {
    const box = qs('#ppTimeline');
    box.replaceChildren();
    if (!points.length) {
        box.appendChild(el('p', 'pp-empty', 'Esta ronda no tiene puntos de control activos.'));
        return;
    }
    points.forEach((p) => {
        const done = !!p.arrivalTime;
        const item = el('div', `pp-item${done ? ' is-done' : ''}`);
        item.appendChild(el('div', 'pp-item__dot', done ? '✓' : String(p.order)));

        const body = el('div', 'pp-item__body');
        const head = el('div', 'pp-item__head');
        head.appendChild(el('span', 'pp-item__name', `${p.order} · ${p.name}`));
        if (done) head.appendChild(el('span', 'pp-item__time', fmtTime(p.arrivalTime)));
        body.appendChild(head);

        const meta = [];
        if (p.expectedArrival) meta.push(`Previsto ${fmtTime(p.expectedArrival)}`);
        if (p.distanceM != null) meta.push(`a ${Math.round(p.distanceM)} m del punto`);
        if (meta.length) body.appendChild(el('p', 'pp-item__meta', meta.join(' · ')));
        if (p.description) body.appendChild(el('p', 'pp-item__note', p.description));

        item.appendChild(body);
        box.appendChild(item);
    });
}

async function startMap(d) {
    const m = await createPatrolMap('map', googleMapsConfig.apiKey, { readOnly: true });
    if (!qs('#map')) { m.destroy(); return; }          // el usuario ya salió de la pantalla
    state.map = m;

    if (d.checkpoints?.length) {
        m.setCheckpoints(d.checkpoints);
    } else {
        m.map.setCenter({ lat: Number(d.siteLat), lng: Number(d.siteLon) });
        m.map.setZoom(16);
    }
}

function cleanup() {
    state.map?.destroy();
    state.map = null;
}

(async function init() {
    qs('.btn-secondary')?.addEventListener('click', () => navigateTo('/private/patrols-planned/list'));
    document.addEventListener('fragment:will-unload', cleanup, { once: true });

    try {
        const detail = await loadDetail();
        if (!qs('#ppTitle')) return;                    // pantalla ya cerrada
        renderHeader(detail);
        renderSummary(detail);
        renderTimeline(detail.checkpoints);
        await startMap(detail);
    } catch (e) {
        console.error('[view-patrol-planned]', e);
    }
})();