import { navigateTo } from '../../../navigation-handler.js';
import loadGoogleMapsAPI from '../../../shared/maps/googlemaps-loader.js';
import { initMap } from '../../../shared/maps/init-map.js';
import { addAdvancedMarker } from '../../../shared/maps/advanced-marker.js';
import { displayAlert } from '../../../shared/display-alert.js';
import { getAccuratePosition, getDistanceMeters } from '../../../shared/maps/map-utils.js';
import { qs } from '../../../shared/dom-utils.js';
import { el, fmtTime, fmtDateTime, api } from '../ops/patrol-exe/patrol-common.js';

let googleMapInstance = null;
let userMarkerInstance = null;

const HOME_PATH = '/private/employees/dashboard';
const RUN_PATH = '/private/patrol-executions/run';

const BADGE = {
    SCHEDULED:   { label: 'Programada',   cls: 'is-scheduled' },
    IN_WINDOW:   { label: 'Por iniciar',  cls: 'is-window' },
    IN_PROGRESS: { label: 'En curso',     cls: 'is-progress' },
    COMPLETED:   { label: 'Completada',   cls: 'is-completed' },
    MISSED:      { label: 'No realizada', cls: 'is-missed' },
    ABORTED:     { label: 'Incompleta',   cls: 'is-aborted' },
};

const state = { panel: null, nearby: null, shownSite: null, busy: false, ac: null, refreshId: null };

const say = (kind, message, ms = 4000) => {
  const a = qs(`.alert-${kind}`);
  if (a) displayAlert(a, message, ms);
  else console.warn(`[patrol-dashboard] ${message}`);
};

// ── mapa ────────────────────────────────────────────────────────────────
const startViewMap = async (nearestSite) => {
  const apiKey = googleMapsConfig.apiKey;

  try {
    if (!googleMapInstance) {
      await loadGoogleMapsAPI(apiKey);
      googleMapInstance = await initMap('map', {
        mapTypeId: 'hybrid',
        zoom: 10,
        center: { lat: -33.4489, lng: -70.6693 }
      });
    }

    if (!nearestSite) return { map: googleMapInstance };

    if (userMarkerInstance) userMarkerInstance.setMap(null);

    userMarkerInstance = await addAdvancedMarker(googleMapInstance, nearestSite.name, nearestSite.lat, nearestSite.lon);
    googleMapInstance.setCenter({ lat: parseFloat(nearestSite.lat), lng: parseFloat(nearestSite.lon) });
    googleMapInstance.setZoom(17);

    return { map: googleMapInstance, nearestSite, initialMarker: userMarkerInstance };

  } catch (error) {
    console.error('[patrol-dashboard.js] Error al cargar la API de Google Maps:', error);
  }
};

// el mapa solo se redibuja si cambió la instalación
async function showSiteOnMap(panel) {
    if (!panel.siteExternalId || panel.siteLatitude == null || state.shownSite === panel.siteExternalId) return;
    const result = await startViewMap({ name: panel.siteName, lat: panel.siteLatitude, lon: panel.siteLongitude });
    if (result?.initialMarker) state.shownSite = panel.siteExternalId;
}

// ── geocerca: solo condiciona INICIAR rondas, no ver el panel ───────────
async function checkNearby(panel) {
    if (!panel.hasActiveShift) return null;
    if (!panel.geofenceMeters || panel.siteLatitude == null) return { ok: true, distance: null };
    try {
        const pos = await getAccuratePosition({
            targetAccuracy: Math.min(25, panel.geofenceMeters),
            maxAccuracy: panel.geofenceMeters,
            waitMs: 8000,
        });
        const d = getDistanceMeters(pos.coords.latitude, pos.coords.longitude,
                                    Number(panel.siteLatitude), Number(panel.siteLongitude));
        return { ok: d <= panel.geofenceMeters, distance: d };
    } catch (e) {
        return { ok: false, distance: null, reason: e.message };
    }
}

const canStartHere = () => state.nearby?.ok === true;

function nearbyNote() {
    const n = state.nearby;
    if (!n || n.ok) return null;
    const box = el('div', 'patrol-note');
    if (n.pending) {
        box.appendChild(el('span', null, 'Verificando tu ubicación…'));
        return box;
    }
    const text = n.reason
        ?? `Estás a ${Math.round(n.distance)} m de la instalación. Acércate (a menos de ${Math.round(state.panel.geofenceMeters)} m) para iniciar rondas.`;
    const btn = el('button', 'btn-link', 'Reintentar ubicación');
    btn.type = 'button';
    btn.dataset.action = 'recheck';
    box.append(el('span', null, text), btn);
    return box;
}

// ── dibujo (todo el texto con textContent, nunca innerHTML) ─────────────
const badge = (code, fallback) => {
    const b = BADGE[code] ?? { label: fallback ?? code, cls: '' };
    return el('span', `status-badge ${b.cls}`, b.label);
};

function renderBanner(current) {
    const box = qs('#patrol-current-banner');
    if (!box) return;
    box.replaceChildren();
    box.hidden = !current;
    if (!current) return;

    const info = el('div', 'patrol-current-banner__info');
    info.append(el('strong', null, 'Tienes una ronda en curso'),
                el('small', null, `${current.patrolName} · ${current.marked} / ${current.total} puntos`));
    const btn = el('button', 'btn-start', 'Continuar');
    btn.type = 'button';
    btn.dataset.action = 'continue';
    box.append(info, btn);
}

function renderNearby() {
    const box = qs('#patrol-nearby-note');
    if (!box) return;
    box.replaceChildren();
    const note = nearbyNote();
    if (note) box.appendChild(note);
}

function renderAgenda(panel) {
    const box = qs('#patrolSchedulesContainer');
    if (!box) return;
    box.replaceChildren();

    if (!panel.hasActiveShift) {
        box.appendChild(el('p', 'patrol-empty', 'Necesitas un turno activo para ver las rondas de tu agenda.'));
        return;
    }
    if (panel.agenda.length === 0) {
        box.appendChild(el('p', 'patrol-empty', 'No hay rondas programadas durante tu turno.'));
        return;
    }
    for (const a of panel.agenda) {
        const card = el('div', 'patrol-card');
        const info = el('div', 'patrol-card__info');
        info.append(el('strong', null, a.patrolName), el('small', null, `Hora programada ${fmtTime(a.startTs)}`));
        if (a.total > 0) info.appendChild(el('small', null, `${a.marked} / ${a.total} puntos`));

        const side = el('div', 'patrol-card__side');
        side.appendChild(badge(a.state, a.stateLabel));
        if (a.canStart && canStartHere()) {
            const btn = el('button', 'btn-start', 'Iniciar');
            btn.type = 'button';
            btn.dataset.action = 'start-planned';
            btn.dataset.id = a.patrolPlannedExternalId;
            side.appendChild(btn);
        }
        card.append(info, side);
        box.appendChild(card);
    }
}

function renderContingency(panel) {
    const box = qs('#patrolFreeTemplatesContainer');
    if (!box) return;
    box.replaceChildren();

    if (!panel.hasActiveShift || panel.contingency.length === 0) {
        box.appendChild(el('p', 'patrol-empty',
            panel.current ? 'Termina tu ronda en curso para iniciar otra.' : 'No hay rutas de contingencia disponibles.'));
        return;
    }
    for (const r of panel.contingency) {
        const card = el('div', 'patrol-card');
        const info = el('div', 'patrol-card__info');
        info.append(el('strong', null, r.name), el('small', null, `${r.checkpoints} puntos`));
        if (r.description) info.appendChild(el('small', null, r.description));
        card.appendChild(info);
        if (canStartHere()) {
            const btn = el('button', 'btn-start is-contingency', 'Iniciar');
            btn.type = 'button';
            btn.dataset.action = 'start-free';
            btn.dataset.id = r.patrolExternalId;
            card.appendChild(btn);
        }
        box.appendChild(card);
    }
}

function renderHistory(panel) {
    const box = qs('#patrolHistoryContainer');
    if (!box) return;
    box.replaceChildren();

    if (panel.history.length === 0) {
        box.appendChild(el('p', 'patrol-empty', 'Aún no has realizado patrullajes.'));
        return;
    }
    for (const h of panel.history) {
        const row = el('div', 'patrol-row');
        const left = el('div', 'patrol-row__info');
        left.append(el('strong', null, h.patrolName),
            el('small', null, `${fmtDateTime(h.startedAt)} · ${h.marked} / ${h.total} puntos${h.free ? ' · Contingencia' : ''}`));
        row.append(left, badge(h.status));
        box.appendChild(row);
    }
}

function render(panel) {
    const title = qs('#lblSiteName');
    if (title) title.textContent = panel.siteName ? `🏢 ${panel.siteName}` : '🏢 Sin turno activo';
    renderBanner(panel.current);
    renderNearby();
    renderAgenda(panel);
    renderContingency(panel);
    renderHistory(panel);
}

// ── carga y acciones ────────────────────────────────────────────────────
async function load({ recheck = false } = {}) {
    try {
        const panel = await api('/panel');
        state.panel = panel;

        const needsCheck = panel.hasActiveShift && (recheck || state.nearby === null);
        if (!panel.hasActiveShift) state.nearby = null;
        if (needsCheck) state.nearby = { ok: false, pending: true };

        render(panel);                       // se dibuja ya, sin esperar al GPS
        void showSiteOnMap(panel);           // el mapa no bloquea la agenda

        if (needsCheck) {
            state.nearby = await checkNearby(panel);
            render(panel);                   // ahora con el resultado de la geocerca
        }
    } catch (err) {
        if (err.status === 401) return;      // ya se está redirigiendo al inicio de sesión
        say('error', err.message, 5000);
    }
}

async function onClick(e) {
    const btn = e.target.closest('button[data-action]');
    if (!btn || state.busy) return;
    const action = btn.dataset.action;

    if (action === 'continue') { navigateTo(RUN_PATH); return; }
    if (action === 'recheck') { await load({ recheck: true }); return; }
    if (action !== 'start-planned' && action !== 'start-free') return;

    state.busy = true;
    document.querySelectorAll('button[data-action^="start"]').forEach((b) => { b.disabled = true; });
    btn.textContent = 'Iniciando…';
    try {
        const geofence = state.panel?.geofenceMeters ?? 0;
        const pos = geofence > 0
            ? await getAccuratePosition({ targetAccuracy: Math.min(25, geofence), maxAccuracy: geofence, waitMs: 10000 })
            : await getAccuratePosition({ targetAccuracy: 100, maxAccuracy: 500, waitMs: 4000 }).catch(() => null);

        await api('/start', {
            method: 'POST',
            body: JSON.stringify({
                patrolPlannedExternalId: action === 'start-planned' ? btn.dataset.id : null,
                patrolExternalId: action === 'start-free' ? btn.dataset.id : null,
                clientTs: new Date().toISOString(),
                latitude: pos?.coords.latitude ?? null,
                longitude: pos?.coords.longitude ?? null,
                clientTimezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
                timezoneSource: 'CLIENT_BROWSER',
            }),
        });
        navigateTo(RUN_PATH);
    } catch (err) {
        if (err.status !== 401) say('error', err.message, 5000);
        await load({ recheck: true });
    } finally {
        state.busy = false;
    }
}

function cleanup() {
    clearInterval(state.refreshId);
    state.ac?.abort();
    state.ac = null;
}

(async function init() {
    const root = qs('.patrol-dashboard-card');
    if (!root) return;

    const ac = new AbortController();
    state.ac = ac;
    const { signal } = ac;

    root.addEventListener('click', onClick, { signal });
    qs('#backToEmployeeDashboard')?.addEventListener('click', () => navigateTo(HOME_PATH, true), { signal });
    document.addEventListener('visibilitychange', () => {
        if (document.visibilityState === 'visible') load({ recheck: true });
    }, { signal });
    document.addEventListener('fragment:will-unload', cleanup, { signal, once: true });

    await load();
    state.refreshId = setInterval(() => {
        if (!document.body.contains(root)) { cleanup(); return; }       // el panel ya no está en pantalla
        if (!state.busy && !document.hidden) load();
    }, 60000);
})();