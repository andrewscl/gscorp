import { fetchWithAuth } from '../../../auth.js';
import { navigateTo } from '../../../navigation-handler.js';
import { qs } from '../../../shared/dom-utils.js';
import { el, fmtTime } from '../../mobile/ops/patrol-exe/patrol-common.js';
import { createPatrolMap } from '../../mobile/ops/patrol-exe/patrol-map.js';

const state = { map: null };

const STATE = {
    COMPLETED:   ['Cumplida',     'ok'],
    IN_PROGRESS: ['En curso',     'info'],
    IN_WINDOW:   ['Pendiente',    'warn'],
    SCHEDULED:   ['Programada',   'muted'],
    MISSED:      ['No realizada', 'bad'],
    CANCELLED:   ['Cancelada',    'muted'],
};

const NO_EXECUTION_TEXT = {
    SCHEDULED: 'Aún no llega la hora de esta ronda.',
    IN_WINDOW: 'La ronda está pendiente: todavía puede iniciarse.',
    MISSED:    'Esta ronda no fue realizada.',
    CANCELLED: 'Esta ronda fue cancelada.',
};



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

    const [label, kind] = STATE[d.state] ?? [d.state, 'muted'];
    const badge = qs('#ppState');
    badge.textContent = label;
    badge.className = `pp-badge pp-badge--${kind}`;
}

function renderSummary(d) {
    const box = qs('#ppSummary');
    box.replaceChildren();

    const ex = d.execution;
    if (!ex) {
        box.appendChild(el('p', 'pp-empty', NO_EXECUTION_TEXT[d.state] ?? ''));
        return;
    }

    // Realizada por
    const who = el('span', 'pp-who');
    who.appendChild(avatar(ex.performedBy, ex.performerPhotoUrl));
    who.appendChild(el('span', 'pp-who__name', ex.performedBy));
    box.appendChild(metric('Realizada por', who));

    // Inicio y término
    let when = `${fmtTime(ex.startedAt)} → `;
    if (ex.endedAt) {
        const mins = Math.round((new Date(ex.endedAt) - new Date(ex.startedAt)) / 60000);
        when += `${fmtTime(ex.endedAt)} · ${mins} min`;
    } else {
        when += 'en curso';
    }
    box.appendChild(metric('Inicio y término', when));

    // Puntos marcados
    const points = d.checkpoints ?? [];
    const marked = points.filter((p) => p.arrivalTime).length;
    box.appendChild(metric('Puntos marcados', `${marked} / ${points.length}`));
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

function avatar(name, url) {
    const box = el('span', 'pp-avatar');
    const initials = name.split(' ').filter(Boolean).slice(0, 2)
        .map((s) => s[0].toUpperCase()).join('');
    const showInitials = () => box.replaceChildren(document.createTextNode(initials));
    if (url) {
        const img = document.createElement('img');
        img.alt = '';
        img.src = url;
        img.addEventListener('error', showInitials);   // si la foto no carga, iniciales
        box.appendChild(img);
    } else {
        showInitials();
    }
    return box;
}

function metric(label, content) {
    const box = el('div', 'pp-metric');
    box.appendChild(el('span', 'pp-metric__label', label));
    const value = el('div', 'pp-metric__value');
    if (typeof content === 'string') value.textContent = content;
    else value.appendChild(content);
    box.appendChild(value);
    return box;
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