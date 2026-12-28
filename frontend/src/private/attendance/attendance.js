import { fetchWithAuth } from '../../auth.js';
import { navigateTo } from '../../navigation-handler.js';
import loadGoogleMapsAPI from '../../shared/maps/googlemaps-loader.js';
import { initMap } from '../../shared/maps/init-map.js';
import { addAdvancedMarker } from '../../shared/maps/advanced-marker.js';
import { displayAlert } from '../../shared/display-alert.js';

const MAX_DISTANCE_GEOFENCE = 35;  // metros máximos hasta el sitio
const TARGET_ACCURACY = 35;        // con esta precisión se acepta de inmediato
const MAX_ACCURACY = 50;           // peor precisión aceptada al agotar la espera
const GPS_WAIT_MS = 12000;
const REQUEST_TIMEOUT_MS = 20000;
const EARLY_OUT_MIN = 15;         // salida con más minutos de anticipación pide confirmar
const LATE_OUT_MIN = 60;          // salida con más minutos de retraso pide confirmar
const DASHBOARD_PATH = '/private/operations/dashboards/security-operator';

let googleMapPromise = null;
let userMarkerInstance = null;
let sitesList = [];
let busy = false;      // hay una marcación o una ubicación en curso
let located = false;   // la última ubicación estaba dentro del radio
let cardState = null;  // último estado recibido del servidor
let confirming = false; // hay una confirmación de salida abierta
let disposed = false;  // el usuario ya salió de esta página

const qs = (s) => document.querySelector(s);
const alertSuccess = qs('.alert-success');
const alertError = qs('.alert-error');
const alertWarning = qs('.alert-warning');
const alertInfo = qs('.alert-info');

// Al salir de la página, este módulo deja de tocar botones y de navegar.
const lifecycle = new AbortController();
document.addEventListener('fragment:will-unload', () => {
  disposed = true;
  lifecycle.abort();
}, { once: true });

function bindEvents() {
  const opts = { signal: lifecycle.signal };
  qs('#att-in')?.addEventListener('click', () => punch('IN'), opts);
  qs('#att-out')?.addEventListener('click', () => requestPunchOut(), opts);
  qs('#att-confirm-yes')?.addEventListener('click', () => { closeConfirm(); punch('OUT'); }, opts);
  qs('#att-confirm-no')?.addEventListener('click', () => { closeConfirm(); syncAttendanceButtons(); }, opts);
  qs('#att-retry')?.addEventListener('click', () => locateAndSync(), opts);
  // Al volver a la app, el estado del turno pudo cambiar.
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible' && located && !busy && !confirming) syncAttendanceButtons();
  }, opts);
}

// ---------- Interfaz ----------

function setButtonsState(inEnabled, outEnabled) {
  if (disposed) return;
  const btnIn = qs('#att-in');
  const btnOut = qs('#att-out');
  if (btnIn) btnIn.disabled = !inEnabled;
  if (btnOut) btnOut.disabled = !outEnabled;
}

function setStatus(text, canRetry = false) {
  if (disposed) return;
  const status = qs('#att-status');
  const retry = qs('#att-retry');
  if (status) status.textContent = text;
  toggle(retry, canRetry);
}

// Se usan el atributo y la clase, por si el CSS del botón define su propio display.
function toggle(element, visible) {
  if (!element) return;
  element.hidden = !visible;
  element.classList.toggle('hidden', !visible);
}

function openConfirm(text) {
  confirming = true;
  setButtonsState(false, false);
  const label = qs('#att-confirm-text');
  if (label) label.textContent = text;
  toggle(qs('#att-confirm'), true);
}

function closeConfirm() {
  confirming = false;
  if (!disposed) toggle(qs('#att-confirm'), false);
}

function notify(target, text, ms) {
  if (!disposed) displayAlert(target, text, ms);
}

// ---------- Mapa (nunca bloquea los botones) ----------

export const startViewMap = async (nearestSite) => {
  try {
    if (!googleMapPromise) {
      googleMapPromise = (async () => {
        await loadGoogleMapsAPI(googleMapsConfig.apiKey);
        return initMap('map', {
          mapTypeId: 'hybrid',
          zoom: 10,
          center: { lat: -33.4489, lng: -70.6693 }
        });
      })();
    }
    const map = await googleMapPromise;
    if (disposed || !nearestSite) return { map };

    if (userMarkerInstance) userMarkerInstance.setMap(null);
    userMarkerInstance = await addAdvancedMarker(map, nearestSite.name, nearestSite.lat, nearestSite.lon);
    map.setCenter({ lat: parseFloat(nearestSite.lat), lng: parseFloat(nearestSite.lon) });
    map.setZoom(17);
    return { map, nearestSite, initialMarker: userMarkerInstance };
  } catch (error) {
    googleMapPromise = null; // permite reintentar
    console.error('[attendance] Error al cargar el mapa:', error);
  }
};

// ---------- Flujo principal ----------

async function locateAndSync() {
  if (busy || disposed) return;
  busy = true;
  located = false;
  setButtonsState(false, false);
  setStatus('Obteniendo ubicación…');
  startViewMap(null);
  try {
    await loadSites();
    const { nearestSite } = await locateNearestSite();
    if (disposed) return;
    startViewMap(nearestSite);
    if (nearestSite.distance > MAX_DISTANCE_GEOFENCE) {
      setStatus(outOfRangeText(nearestSite), true);
      return;
    }
    located = true;
    await syncAttendanceButtons();
  } catch (e) {
    console.error('[attendance] locateAndSync', e);
    setStatus(e?.message || 'No fue posible obtener la ubicación.', true);
  } finally {
    busy = false;
  }
}

async function loadSites() {
  const res = await fetchWithAuth('/api/sites/user-sites', { credentials: 'same-origin' });
  if (!res?.ok) throw new Error('No se pudo cargar la lista de sitios. Reintenta.');
  sitesList = await res.json();
  if (!sitesList.length) throw new Error('No tienes sitios configurados.');
}

async function locateNearestSite() {
  const pos = await getCurrentPosition();
  const nearestSite = getNearestSite(pos.coords.latitude, pos.coords.longitude, sitesList);
  if (!nearestSite) throw new Error('No se encontró ningún sitio con coordenadas.');
  return { pos, nearestSite };
}

const outOfRangeText = (site) =>
  `El sitio más cercano es "${site.name}", a ${site.distance.toFixed(0)} m. ` +
  `Debes estar a ${MAX_DISTANCE_GEOFENCE} m o menos para marcar.`;

async function syncAttendanceButtons() {
  try {
    const res = await fetchWithAuth('/api/attendance/attendance-card-state');
    if (!res?.ok) throw new Error(`Estado ${res?.status}`);
    const card = await res.json();
    cardState = card;
    switch (card.status) {
      case 'CHECK_IN':
        setButtonsState(true, false);
        setStatus(card.statusText || 'Puedes marcar tu entrada.');
        break;
      case 'IN_PROGRESS':
        setButtonsState(false, true);
        setStatus(card.statusText || 'Turno en curso. Puedes marcar tu salida.');
        break;
      default:
        setButtonsState(false, false);
        setStatus(card.statusText || 'No tienes un turno para marcar en este horario.', true);
    }
  } catch (e) {
    console.error('[attendance] syncAttendanceButtons', e);
    setButtonsState(false, false);
    setStatus('No se pudo consultar el estado de tu turno.', true);
  }
}

// Texto de confirmación para una salida fuera de lo normal, o null si es normal.
function checkOutWarning() {
  if (!cardState?.shiftEndTs) return null;
  const end = new Date(cardState.shiftEndTs);
  const minutes = Math.round((end - Date.now()) / 60000);
  const endText = formatDateTime(end);
  if (minutes > EARLY_OUT_MIN) {
    return `Tu turno termina el ${endText}: faltan ${formatDuration(minutes)}. ` +
           'Si marcas la salida ahora, el turno quedará cerrado. ¿Quieres continuar?';
  }
  if (-minutes > LATE_OUT_MIN) {
    return `Vas a cerrar el turno que terminó el ${endText}, con la hora de ahora como salida. ` +
           '¿Quieres continuar?';
  }
  return null;
}

const formatDuration = (minutes) => {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return [h ? `${h} h` : '', m ? `${m} min` : ''].filter(Boolean).join(' ');
};

const formatDateTime = (date) => {
  const day = date.toLocaleDateString('es-CL', { day: '2-digit', month: '2-digit' });
  const time = date.toLocaleTimeString('es-CL', { hour: '2-digit', minute: '2-digit', hour12: false });
  return `${day} a las ${time}`;
};

function requestPunchOut() {
  if (busy || disposed) return;
  const warning = checkOutWarning();
  if (warning && qs('#att-confirm')) openConfirm(warning);
  else punch('OUT');
}

async function punch(kind) {
  if (busy || disposed) return;
  busy = true;
  setButtonsState(false, false);
  setStatus('Verificando ubicación…');
  try {
    const { pos, nearestSite } = await locateNearestSite();
    if (disposed) return;
    if (nearestSite.distance > MAX_DISTANCE_GEOFENCE) {
      located = false;
      notify(alertWarning, outOfRangeText(nearestSite), 5000);
      setStatus(outOfRangeText(nearestSite), true);
      return;
    }
    setStatus(`Registrando ${kind === 'IN' ? 'entrada' : 'salida'} en ${nearestSite.name}…`);
    const data = await sendPunch(kind, pos);

    const hora = data.ts
      ? ' a las ' + new Date(data.ts).toLocaleTimeString('es-CL', { hour12: false }) : '';
    const text = `${data.action === 'OUT' ? 'Salida' : 'Entrada'} registrada${hora}. ✅`;
    notify(alertSuccess, text, 3000);
    setStatus(text);
    setTimeout(() => { if (!disposed) navigateTo(DASHBOARD_PATH); }, 1500);
  } catch (e) {
    console.error('[attendance] punch', e);
    notify(alertError, 'Error en marcación: ' + (e?.message || 'desconocido'), 5000);
    // El servidor pudo haber guardado la marcación: se muestra su estado real.
    if (!disposed) await syncAttendanceButtons();
  } finally {
    busy = false;
  }
}

async function sendPunch(kind, pos) {
  const endpoint = qs('#att-widget')?.dataset.punchEndpoint || '/api/attendance/punch';
  const ac = new AbortController();
  const timer = setTimeout(
    () => ac.abort(new Error('El servidor tardó demasiado. Revisa el estado antes de reintentar.')),
    REQUEST_TIMEOUT_MS);
  try {
    const res = await fetchWithAuth(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
      body: JSON.stringify({
        expectedAction: kind,
        clientTs: new Date().toISOString(),
        lat: pos.coords.latitude,
        lon: pos.coords.longitude,
        accuracy: pos.coords.accuracy,
        clientTimezone: Intl.DateTimeFormat().resolvedOptions().timeZone
      }),
      signal: ac.signal,
      credentials: 'same-origin'
    });
    if (!res) throw new Error('Sin respuesta del servidor.');
    const raw = await res.text();
    let data = {};
    try { data = JSON.parse(raw); } catch { /* respuesta que no es JSON */ }
    if (!res.ok) {
      throw new Error(data.details || data.message || data.error || `Error ${res.status}`);
    }
    return data;
  } finally {
    clearTimeout(timer);
  }
}

// ---------- Ubicación ----------

function getDistanceMeters(lat1, lon1, lat2, lon2) {
  const R = 6371000;
  const toRad = (x) => x * Math.PI / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a = Math.sin(dLat / 2) ** 2 +
            Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function getNearestSite(userLat, userLon, sites) {
  let nearest = null;
  for (const site of sites) {
    if (typeof site.lat !== 'number' || typeof site.lon !== 'number') continue;
    const distance = getDistanceMeters(userLat, userLon, site.lat, site.lon);
    if (!nearest || distance < nearest.distance) nearest = { ...site, distance };
  }
  return nearest;
}

function getCurrentPosition() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('Este dispositivo no permite obtener la ubicación.'));
      return;
    }
    let best = null;
    let done = false;
    let watchId = null;
    let timerId = null;

    const finish = (callback, value) => {
      if (done) return;
      done = true;
      clearTimeout(timerId);
      if (watchId !== null) navigator.geolocation.clearWatch(watchId);
      callback(value);
    };

    timerId = setTimeout(() => {
      if (!best) {
        finish(reject, new Error('No se pudo obtener tu ubicación. Revisa que el GPS esté activo.'));
      } else if (best.coords.accuracy > MAX_ACCURACY) {
        finish(reject, new Error(
          `Ubicación imprecisa (±${Math.round(best.coords.accuracy)} m). ` +
          'Activa la ubicación precisa y reintenta en un lugar abierto.'));
      } else {
        finish(resolve, best);
      }
    }, GPS_WAIT_MS);

    watchId = navigator.geolocation.watchPosition(
      (position) => {
        if (!best || position.coords.accuracy < best.coords.accuracy) best = position;
        if (position.coords.accuracy <= TARGET_ACCURACY) finish(resolve, position);
      },
      (error) => {
        // Solo el permiso denegado es definitivo; los demás errores pueden recuperarse.
        if (error.code === 1) {
          finish(reject, new Error('Debes permitir el acceso a tu ubicación para marcar.'));
        }
      },
      { enableHighAccuracy: true, timeout: GPS_WAIT_MS, maximumAge: 0 }
    );
  });
}

// ---------- Inicio (al final, con todo ya definido) ----------

(async function init() {
  bindEvents();
  await locateAndSync();
})();
