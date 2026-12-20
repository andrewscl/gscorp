import { navigateTo } from '../../../../navigation-handler.js';
import { displayAlert } from '../../../../shared/display-alert.js';
import { qs } from '../../../../shared/dom-utils.js';
import { el, fmtTime, api } from '../../ops/patrol-exe/patrol-common.js';
import { getAccuratePosition, getDistanceMeters } from '../../../../shared/maps/map-utils.js';
import { createPatrolMap } from './patrol-map.js';
import { compressImage, uploadPhoto, listPhotos, fetchPhotoUrl, revokePhotoUrls } from './patrol-photos.js';

const say = (type, message, ms = 4000) => displayAlert(qs(`.alert-${type}`), message, ms);

const PANEL_PATH = '/private/patrols/patrol-dashboard';   // misma ruta que se ve en tu consola al abrir el panel

const STATUS_LABEL = { IN_PROGRESS: 'En curso', COMPLETED: 'Completada', ABORTED: 'Abortada' };

const state = { view: null, timer: null, ac: null, busy: false, map: null, pos:null, watchId: null,
    photos: [], photoBusy: false, photoTarget: null };

function startTimer(startedAt, node) {
    if (!node) return;
    clearInterval(state.timer);
    const t0 = new Date(startedAt).getTime();
    const tick = () => {
        const s = Math.max(0, Math.floor((Date.now() - t0) / 1000));
        const hh = String(Math.floor(s / 3600)).padStart(2, '0');
        const mm = String(Math.floor((s % 3600) / 60)).padStart(2, '0');
        const ss = String(s % 60).padStart(2, '0');
        node.textContent = `⏱️ ${hh}:${mm}:${ss}`;
    };
    tick();
    state.timer = setInterval(tick, 1000);
}

function renderHeader(view) {
    qs('#patrol-status').textContent = STATUS_LABEL[view.status] ?? view.status;
    qs('#patrol-title').textContent = view.patrolName;
    qs('#patrol-location').textContent = `📍 ${view.siteName}`;
    qs('#progress-text').textContent = `${view.marked} / ${view.total}`;
    qs('#patrol-progress-bar').style.width =
        `${view.total ? Math.round((view.marked / view.total) * 100) : 0}%`;
    startTimer(view.startedAt, qs('#patrol-timer'));
    updateEndButton(view);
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
        if (done || active) body.appendChild(buildCheckpointPhotos(p));
        if (active) {
            const btn = el('button', 'btn-scan', '📍 Marcar punto');
            btn.type = 'button';
            btn.dataset.action = 'mark';
            btn.dataset.id = p.checkpointExternalId;
            body.appendChild(btn);
        }
        card.appendChild(body);
        item.appendChild(card);
        box.appendChild(item);
    });
}

async function startMap() {
    try {
        const m = await createPatrolMap('map', googleMapsConfig.apiKey);
        if (state.ac?.signal.aborted || !qs('#map')) { m.destroy(); return; }
        state.map = m;
        m.setCheckpoints(state.view.checkpoints);   // state.view, no el view viejo
        if (state.pos) m.setMyPosition(state.pos.lat, state.pos.lng);
    } catch (e) {
        console.error('[patrol-execution] no se pudo cargar el mapa', e);
    }
}

function cleanup() {
    if (state.watchId != null) navigator.geolocation.clearWatch(state.watchId);
    clearInterval(state.timer);
    state.ac?.abort();
    state.map?.destroy(); state.map = null;
    revokePhotoUrls();
}

const isClosed = (err) =>
    err.status === 409 && /ya no está en curso|ya fue cerrada/i.test(err.message);

function leaveClosedRound(message) {
    say('error', message, 3000);
    setTimeout(() => navigateTo(PANEL_PATH), 2000);
}

async function onMark(btn) {
    const view = state.view;
    const label = btn.textContent;
    state.busy = true;
    btn.disabled = true;
    btn.textContent = 'Obteniendo ubicación…';
    try {
        const max = view.maxDistanceMeters;      // 35, viene del servidor
        const pos = await getAccuratePosition({
            targetAccuracy: Math.min(25, max),
            maxAccuracy: max,
            waitMs: 10000,
        });

        btn.textContent = 'Marcando…';
        const updated = await api(`/${view.externalId}/checkpoints/${btn.dataset.id}/mark`, {
            method: 'POST',
            body: JSON.stringify({
                latitude: pos.coords.latitude,
                longitude: pos.coords.longitude,
                accuracyM: pos.coords.accuracy,
                clientTs: new Date().toISOString(),
            }),
        });
        state.view = updated;                    // el servidor devuelve la ronda ya actualizada
        renderHeader(updated);
        renderCheckpoints(updated);
        state.map?.setCheckpoints(state.view.checkpoints);
        renderHint();
    } catch (err) {
        if (isClosed(err)) { leaveClosedRound(err.message); return; }
        if (err.status !== 401) say('error', err.message, 5000);
        btn.disabled = false;
        btn.textContent = label;
    } finally {
        state.busy = false;
    }
}


function updateEndButton(view) {
    const btn = qs('#btnEnd');
    if (!btn) return;
    const complete = view.marked === view.total;
    btn.disabled = false;
    btn.textContent = complete ? 'Finalizar ronda' : 'Cerrar sin completar';
    btn.classList.toggle('is-partial', !complete);
}

function askFinish() {
    const view = state.view;
    const complete = view.marked === view.total;
    qs('#finishText').textContent = complete
        ? `Marcaste los ${view.total} puntos. La ronda quedará completada.`
        : `Marcaste ${view.marked} de ${view.total} puntos. La ronda quedará abortada.`;
    qs('#finishReasonBox').hidden = complete;
    qs('#finishReason').value = '';
    qs('#finishError').textContent = '';
    qs('#finishDialog').showModal();
    qs('#finishConfirm').classList.toggle('is-partial', !complete);
}

async function onFinish() {
    const view = state.view;
    const complete = view.marked === view.total;
    const reason = qs('#finishReason').value.trim();
    const errorBox = qs('#finishError');

    if (!complete && !reason) {
        errorBox.textContent = 'Indica el motivo para cerrar la ronda.';
        return;
    }

    state.busy = true;
    qs('#finishConfirm').disabled = true;
    try {
        await api(`/${view.externalId}/finish`, {
            method: 'POST',
            body: JSON.stringify(complete ? {} : { reason }),
        });
        qs('#finishDialog').close();
        say('success', complete ? 'Ronda finalizada.' : 'Ronda cerrada.', 2000);
        setTimeout(() => navigateTo(PANEL_PATH), 1500);
    } catch (err) {
        if (isClosed(err)) { qs('#finishDialog').close(); leaveClosedRound(err.message); return; }
        if (err.status !== 401) errorBox.textContent = err.message;
    } finally {
        state.busy = false;
        qs('#finishConfirm').disabled = false;
    }
}


function renderHint() {
    const hint = qs('#nextHint');
    if (!hint || !state.view) return;
    const next = state.view.checkpoints.find(p => !p.arrivalTime);
    if (!next) { hint.textContent = 'Todos los puntos marcados. Ya puedes finalizar.'; return; }
    if (!state.pos) { hint.textContent = 'Buscando tu ubicación…'; return; }

    const d = Math.round(getDistanceMeters(state.pos.lat, state.pos.lng,
                                           Number(next.latitude), Number(next.longitude)));
    const weak = state.pos.acc > state.view.maxDistanceMeters;
    hint.textContent = `Punto ${next.order}: a ${d} m` +
        (weak ? ` · señal GPS débil (±${Math.round(state.pos.acc)} m)`
              : d <= state.view.maxDistanceMeters ? ' · ya puedes marcar' : '');
}

function startWatch() {
    if (!navigator.geolocation) return;
    state.watchId = navigator.geolocation.watchPosition(
        (p) => {
            if (state.ac?.signal.aborted) return;
            state.pos = { lat: p.coords.latitude, lng: p.coords.longitude, acc: p.coords.accuracy };
            state.map?.setMyPosition(state.pos.lat, state.pos.lng);
            renderHint();
        },
        () => { /* sin permiso o sin señal: la pantalla sigue funcionando */ },
        { enableHighAccuracy: true, maximumAge: 5000, timeout: 20000 }
    );
}


async function loadPhotos() {
    try {
        const list = await listPhotos(state.view.externalId);
        if (state.ac?.signal.aborted) return;
        state.photos = list;
        renderPhotos();
        renderCheckpoints(state.view);
    } catch (e) {
        console.error('[patrol-execution] no se pudieron cargar las fotos', e);
    }
}

function renderPhotos() {
    const items = qs('#roundPhotoStrip');
    if (!items) return;
    items.replaceChildren();

    const round = state.photos.filter((p) => p.kind === 'ROUND');
    qs('#roundPhotoCount').textContent = round.length;

    round.forEach((p) => items.appendChild(buildThumb(p, 'Foto de la ronda')));
}

async function onPhotoPicked(input) {
    const file = input.files?.[0];
    input.value = '';
    const target = state.photoTarget;
    if (!file || !target || state.photoBusy) return;

    const btn = target.btn;
    const original = btn.innerHTML;
    state.photoBusy = true;
    btn.disabled = true;
    btn.textContent = '…';
    try {
        const blob = await compressImage(file);
        const saved = await uploadPhoto(state.view.externalId, target.kind, blob, target.checkpointId);
        if (state.ac?.signal.aborted) return;
        state.photos.push(saved);
        renderPhotos();
        renderCheckpoints(state.view);
        say('success', 'Foto agregada.', 1500);
    } catch (err) {
        if (isClosed(err)) { leaveClosedRound(err.message); return; }
        say('error', err.message, 5000);
    } finally {
        state.photoBusy = false;
        state.photoTarget = null;
        btn.disabled = false;
        btn.innerHTML = original;
    }
}


function buildCheckpointPhotos(p) {
    const row = el('div', 'checkpoint-photos');
    state.photos
        .filter((ph) => ph.kind === 'CHECKPOINT' && ph.checkpointExternalId === p.checkpointExternalId)
        .forEach((ph) => row.appendChild(buildThumb(ph, `Foto del punto ${p.order}`)));

    const add = el('button', 'photo-add', '📷');
    add.type = 'button';
    add.dataset.action = 'photo';
    add.dataset.id = p.checkpointExternalId;
    add.setAttribute('aria-label', `Agregar foto al punto ${p.order}`);
    row.appendChild(add);
    return row;
}

function askPhoto(btn) {
    const checkpointId = btn.dataset.id || null;     // sin id → foto de la ronda
    state.photoTarget = { btn, kind: checkpointId ? 'CHECKPOINT' : 'ROUND', checkpointId };
    qs('#photoInput').click();
}

function buildThumb(photo, label) {
    const thumb = el('button', 'photo-thumb');
    thumb.type = 'button';
    thumb.dataset.action = 'view-photo';
    thumb.dataset.caption = `${label} · ${fmtTime(photo.takenAt)}`;
    thumb.setAttribute('aria-label', `Ver: ${label}`);

    const img = document.createElement('img');
    img.alt = label;
    thumb.appendChild(img);

    fetchPhotoUrl(state.view.externalId, photo.externalId)
        .then((url) => { if (!state.ac?.signal.aborted && img.isConnected) img.src = url; })
        .catch(() => thumb.classList.add('is-error'));
    return thumb;
}

function openViewer(thumb) {
    const src = thumb.querySelector('img')?.src;
    if (!src) return;                                   // todavía cargando o con error
    const caption = thumb.dataset.caption;
    qs('#photoViewerImg').src = src;
    qs('#photoViewerImg').alt = caption;
    qs('#photoViewerCaption').textContent = caption;
    qs('#photoViewer').showModal();
}


(async function init() {
    const root = qs('.patrol-execution');
    if (!root) return;

    state.ac = new AbortController();
    const { signal } = state.ac;

    root.addEventListener('click', (e) => {
        const mark = e.target.closest('button[data-action="mark"]');
        if (mark && !state.busy) { onMark(mark); return; }

        const photo = e.target.closest('button[data-action="photo"]');
        if (photo && !state.photoBusy) askPhoto(photo);

        const view = e.target.closest('button[data-action="view-photo"]');
        if (view) openViewer(view);
    }, { signal });

    qs('#backToPanel')?.addEventListener('click', () => navigateTo(PANEL_PATH), { signal });
    qs('#btnEnd')?.addEventListener('click', askFinish, { signal });
    qs('#finishCancel')?.addEventListener('click', () => qs('#finishDialog').close(), { signal });
    qs('#finishConfirm')?.addEventListener('click', onFinish, { signal });
    qs('#photoInput')?.addEventListener('change', (e) => onPhotoPicked(e.target), { signal });

    const viewer = qs('#photoViewer');
    qs('#photoViewerClose')?.addEventListener('click', () => viewer.close(), { signal });
    viewer?.addEventListener('click', (e) => { if (e.target === viewer) viewer.close(); }, { signal });
    viewer?.addEventListener('close', () => qs('#photoViewerImg').removeAttribute('src'), { signal });

    document.addEventListener('fragment:will-unload', cleanup, { signal, once: true });
    try {
        const view = await api('/current');                 // 204 -> null
        if (signal.aborted) return;
        if (!view) { navigateTo(PANEL_PATH); return; }       // no hay ronda en curso
        state.view = view;
        renderHeader(view);
        renderCheckpoints(view);
        startMap();
        startWatch();
        renderHint();
        loadPhotos();
    } catch (err) {
        if (err.status !== 401) say('error', err.message, 4000);
    }
})();