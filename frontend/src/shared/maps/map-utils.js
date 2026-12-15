

//Funciones de utilidad operativa
export function getDistanceMeters(lat1, lon1, lat2, lon2) {
  // Fórmula Haversine
  const R = 6371000; // Radio tierra en metros
  const toRad = x => x * Math.PI / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a = Math.sin(dLat/2) * Math.sin(dLat/2) +
            Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) *
            Math.sin(dLon/2) * Math.sin(dLon/2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
  return R * c;
}

export function getNearestSite(userLat, userLon, sites) {
  let nearest = null;
  let minDistance = Infinity;
  for (const site of sites) {
    if (typeof site.lat !== 'number' || typeof site.lon !== 'number') continue;
    const d = getDistanceMeters(userLat, userLon, site.lat, site.lon);
    if (d < minDistance) {
      minDistance = d;
      nearest = { ...site, distance: d };
    }
  }
  return nearest;
}

export const getCurrentPosition = () => new Promise((resolve, reject) => {
  if (!navigator.geolocation) return reject(new Error('Geolocalización no soportada'));
  navigator.geolocation.getCurrentPosition(
    (p) => resolve(p),
    (e) => reject(new Error(e.message || 'No se pudo obtener ubicación')),
    { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 }
  );
});

const GEO_MESSAGES = {
  1: 'Permite el acceso a la ubicación para continuar.',
  2: 'No se pudo determinar la ubicación. Revisa el GPS.',
  3: 'La ubicación tardó demasiado. Inténtalo de nuevo.',
};

/**
 * Espera lecturas sucesivas del GPS y entrega la más precisa.
 * Termina en cuanto una lectura cumple targetAccuracy o al agotarse waitMs.
 */
export const getAccuratePosition = ({
  targetAccuracy = 50,
  maxAccuracy = 100,
  waitMs = 5000,
} = {}) => new Promise((resolve, reject) => {
  if (!navigator.geolocation) {
    reject(new Error('Este dispositivo no permite obtener la ubicación.'));
    return;
  }

  let watchId = null;
  let timerId = null;
  let best = null;
  let finished = false;

  const finish = (callback, value) => {
    if (finished) return;
    finished = true;
    if (watchId !== null) navigator.geolocation.clearWatch(watchId);
    clearTimeout(timerId);
    callback(value);
  };

  watchId = navigator.geolocation.watchPosition(
    (position) => {
      if (!best || position.coords.accuracy < best.coords.accuracy) best = position;
      if (position.coords.accuracy <= targetAccuracy) finish(resolve, position);
    },
    (error) => {
      // sin permiso no hay nada que rescatar; con otro error, una lectura buena ya obtenida se aprovecha
      if (error.code !== 1 && best && best.coords.accuracy <= maxAccuracy) finish(resolve, best);
      else finish(reject, new Error(GEO_MESSAGES[error.code] ?? 'No se pudo obtener la ubicación.'));
    },
    { enableHighAccuracy: true, timeout: waitMs + 5000, maximumAge: 0 }
  );

  timerId = setTimeout(() => {
    if (!best) {
      finish(reject, new Error('No se pudo obtener la ubicación.'));
    } else if (best.coords.accuracy > maxAccuracy) {
      finish(reject, new Error(
        `Ubicación imprecisa (±${Math.round(best.coords.accuracy)} m). ` +
        'Activa la ubicación precisa y vuelve a intentar en un lugar abierto.'));
    } else {
      finish(resolve, best);
    }
  }, waitMs);
});