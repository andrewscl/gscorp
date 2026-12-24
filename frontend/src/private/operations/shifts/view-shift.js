// js/private/operations/shifts/view-shift.js
import { fetchWithAuth } from '../../../auth.js';
import { navigateTo } from '../../../navigation-handler.js';
import { qs } from '../../../shared/dom-utils.js';
import { displayAlert } from '../../../shared/display-alert.js';
import { el } from '../../mobile/ops/patrol-exe/patrol-common.js';
import { createShiftMap } from './shifts-map.js';

const STATE = {
    COMPLETED:    ['Cumplido',            'ok'],
    IN_PROGRESS:  ['En curso',            'info'],
    SCHEDULED:    ['Programado',          'muted'],
    LATE:         ['Sin marcar entrada',  'warn'],
    MISSING_EXIT: ['Falta marcar salida', 'warn'],
    UNASSIGNED:   ['Por asignar',         'warn'],
    UNCOVERED:    ['No cubierto',         'bad'],
    CANCELLED:    ['Cancelado',           'muted'],
};

const NO_MARK_TEXT = {
    SCHEDULED:  'El turno aún no comienza.',
    UNASSIGNED: 'Todavía no hay un guardia asignado a este turno.',
    LATE:       'El turno ya comenzó y aún no se registra la entrada.',
    UNCOVERED:  'No se registró la entrada de un guardia en este turno.',
    CANCELLED:  'Este turno fue cancelado.',
};

const view = { map: null, photo: null, closed: false };

// ── Formato ──────────────────────────────────────────────────────────────
const cap = (s) => s.charAt(0).toUpperCase() + s.slice(1);

const fmtDate = (iso) => new Date(`${iso}T00:00:00`).toLocaleDateString('es-CL',
    { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

const hour = (ts, timeZone) => new Date(ts).toLocaleTimeString('es-CL',
    { hour: '2-digit', minute: '2-digit', hourCycle: 'h23', timeZone });

const minutes = (from, to) => Math.round((new Date(to) - new Date(from)) / 60000);

function duration(mins) {
    const h = Math.floor(mins / 60);
    const m = mins % 60;
    return [h && `${h} h`, (m || !h) && `${m} min`].filter(Boolean).join(' ');
}

/** "a la hora", "12 min antes" o "12 min después" respecto de lo programado. */
function punctuality(planned, real) {
    const diff = minutes(planned, real);
    if (diff === 0) return 'a la hora';
    return `${duration(Math.abs(diff))} ${diff < 0 ? 'antes' : 'después'}`;
}

function place(mark, radius) {
    if (mark.distanceM == null) return 'Sin ubicación registrada';
    const d = `a ${Math.round(mark.distanceM).toLocaleString('es-CL')} m del sitio`;
    return mark.distanceM <= radius ? `En el sitio (${d})` : `Fuera del radio permitido (${d})`;
}

// ── Piezas ───────────────────────────────────────────────────────────────
function metric(label, value, note) {
    const box = el('div', 'pp-metric');
    box.appendChild(el('span', 'pp-metric__label', label));
    box.appendChild(el('div', 'pp-metric__value', value));
    if (note) box.appendChild(el('span', 'vs-metric__note', note));
    return box;
}

function avatar(name, url) {
    const initials = name.split(' ').filter(Boolean).slice(0, 2).map((s) => s[0].toUpperCase()).join('');
    const box = el('button', 'pp-avatar vs-avatar', initials);
    box.type = 'button';
    box.disabled = true;                      // se habilita solo si la foto carga
    box.setAttribute('aria-label', `Ver foto de ${name}`);
    if (url) loadPhoto(url).then((src) => {
        const img = document.createElement('img');
        img.alt = '';
        img.src = src;
        box.replaceChildren(img);
        box.disabled = false;
        box.dataset.caption = name;
    }).catch(() => {});                       // sin foto quedan las iniciales
    return box;
}

// Se pide con el JWT: una etiqueta <img src="/files/..."> no lo envía
async function loadPhoto(url) {
    const res = await fetchWithAuth(url, { headers: { Accept: 'image/*' } });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const blob = await res.blob();
    if (view.closed) throw new Error('Pantalla cerrada');
    view.photo = URL.createObjectURL(blob);
    return view.photo;
}

// ── Secciones ────────────────────────────────────────────────────────────
function renderHeader(d) {
    const tz = d.timeZone;
    qs('#vsTitle').textContent = d.zoneName ? `${d.siteName} · ${d.zoneName}` : d.siteName;
    qs('#vsSub').textContent =
        `${cap(fmtDate(d.shiftDate))}, ${hour(d.startTs, tz)} a ${hour(d.endTs, tz)}`;
    const [label, kind] = STATE[d.state] ?? [d.state, 'muted'];
    const box = qs('#vsState');
    box.textContent = label;
    box.className = `pp-badge pp-badge--${kind}`;
}

function renderGuard(d) {
    const box = qs('#vsGuard');
    box.replaceChildren();
    box.hidden = !d.guard;
    if (!d.guard) return;
    const text = el('div', 'vs-guard__text');
    text.appendChild(el('span', 'pp-metric__label', d.checkIn ? 'Guardia en el turno' : 'Guardia asignado'));
    text.appendChild(el('strong', 'vs-guard__name', d.guard.name));
    if (d.guard.position) text.appendChild(el('span', 'vs-guard__role', d.guard.position));
    box.append(avatar(d.guard.name, d.guard.photoUrl), text);
}

function renderSummary(d) {
    const box = qs('#vsSummary');
    box.replaceChildren();
    if (!d.checkIn) {
        box.appendChild(el('p', 'pp-empty', NO_MARK_TEXT[d.state] ?? 'No hay marcaciones en este turno.'));
        return;
    }
    const tz = d.timeZone;
    box.appendChild(metric('Entrada', hour(d.checkIn.ts, tz), punctuality(d.startTs, d.checkIn.ts)));
    box.appendChild(d.checkOut
        ? metric('Salida', hour(d.checkOut.ts, tz), punctuality(d.endTs, d.checkOut.ts))
        : metric('Salida', '—', d.state === 'IN_PROGRESS' ? `Prevista ${hour(d.endTs, tz)}` : 'No se registró'));

    const planned = duration(minutes(d.startTs, d.endTs));
    if (d.checkOut) {
        box.appendChild(metric('Tiempo en el sitio',
            duration(minutes(d.checkIn.ts, d.checkOut.ts)), `Programado ${planned}`));
    } else {
        box.appendChild(metric('Duración programada', planned));
    }
}

function timelineItem({ ts, done, name, meta }, tz) {
    const item = el('div', `pp-item${done ? ' is-done' : ''}`);
    item.appendChild(el('div', 'pp-item__dot', done ? '✓' : '•'));
    const body = el('div', 'pp-item__body');
    const head = el('div', 'pp-item__head');
    head.appendChild(el('span', 'pp-item__name', name));
    head.appendChild(el('span', 'pp-item__time', hour(ts, tz)));
    body.appendChild(head);
    if (meta) body.appendChild(el('p', 'pp-item__meta', meta));
    item.appendChild(body);
    return item;
}

function renderTimeline(d) {
    const events = [
        { ts: d.startTs, name: 'Inicio programado' },
        { ts: d.endTs, name: 'Término programado' },
    ];
    if (d.checkIn) events.push({ ts: d.checkIn.ts, done: true,
        name: 'Marcó entrada', meta: place(d.checkIn, d.geofenceMeters) });
    if (d.checkOut) events.push({ ts: d.checkOut.ts, done: true,
        name: 'Marcó salida', meta: place(d.checkOut, d.geofenceMeters) });
    events.sort((a, b) => new Date(a.ts) - new Date(b.ts));
    qs('#vsTimeline').replaceChildren(...events.map((e) => timelineItem(e, d.timeZone)));
}

function renderLegend(d) {
    const rows = [`Radio permitido para marcar: ${Math.round(d.geofenceMeters)} m`];
    if (d.checkIn) rows.push(`Entrada: ${place(d.checkIn, d.geofenceMeters)}`);
    if (d.checkOut) rows.push(`Salida: ${place(d.checkOut, d.geofenceMeters)}`);
    qs('#vsLegend').replaceChildren(...rows.map((t) => el('li', null, t)));
}

async function startMap(d) {
    const map = await createShiftMap('map', googleMapsConfig.apiKey, {
        site: { lat: d.siteLat, lon: d.siteLon },
        radius: d.geofenceMeters,
        checkIn: d.checkIn,
        checkOut: d.checkOut,
    });
    if (view.closed) { map.destroy(); return; }
    view.map = map;
}

// ── Ciclo de vida ────────────────────────────────────────────────────────
async function loadDetail() {
    const res = await fetchWithAuth(`/api/shifts/${qs('#shiftExternalId').value}/detail`);
    if (!res.ok) throw new Error(res.status === 404
        ? 'No encontramos este turno o no tienes acceso a él.'
        : `No se pudo cargar el turno (HTTP ${res.status}).`);
    return res.json();
}

function cleanup() {
    view.closed = true;
    view.map?.destroy();
    if (view.photo) URL.revokeObjectURL(view.photo);
    qs('#vsViewer')?.close();
}

function bindEvents() {
    qs('.btn-secondary')?.addEventListener('click', () => navigateTo('/private/shifts/list'));
    document.addEventListener('fragment:will-unload', cleanup, { once: true });

    const viewer = qs('#vsViewer');
    qs('.view-shift').addEventListener('click', (e) => {
        const photo = e.target.closest('.vs-avatar');
        if (photo && view.photo) {
            qs('#vsViewerImg').src = view.photo;
            qs('#vsViewerImg').alt = photo.dataset.caption;
            qs('#vsViewerCaption').textContent = photo.dataset.caption;
            viewer.showModal();
        }
        if (e.target === viewer || e.target.closest('[data-action="close-viewer"]')) viewer.close();
    });
}

(async function init() {
    bindEvents();
    let d;
    try {
        d = await loadDetail();
        if (view.closed) return;
        renderHeader(d);
        renderGuard(d);
        renderSummary(d);
        renderTimeline(d);
        renderLegend(d);
    } catch (e) {
        console.error('[view-shift]', e);
        if (!view.closed) displayAlert(qs('.alert-error'), e.message, 6000);
        return;
    }
    try {
        await startMap(d);
    } catch (e) {
        console.error('[view-shift] mapa', e);      // el resto de la pantalla sigue sirviendo
        if (!view.closed) qs('#map').replaceChildren(el('p', 'pp-empty vs-map-error', 'No se pudo cargar el mapa.'));
    }
})();
