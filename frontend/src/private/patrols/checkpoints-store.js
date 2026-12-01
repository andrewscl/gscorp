export const toInt = (v, fallback) => {
    const n = parseInt(v, 10);
    return Number.isNaN(n) ? fallback : n;       // 0 es válido; "|| 5" lo convertía en 5
};

const pendingKey = (uuid) => `pending_checkpoints:${uuid}`;
const returningKey = (uuid) => `checkpoints_returning:${uuid}`;

export function readPending(uuid) {
    const raw = localStorage.getItem(pendingKey(uuid));
    if (raw === null) return null;               // null = no hubo cambios en el mapa
    try { const v = JSON.parse(raw); return Array.isArray(v) ? v : null; } catch { return null; }
}
export const writePending = (uuid, list) => localStorage.setItem(pendingKey(uuid), JSON.stringify(list));
export const clearPending = (uuid) => localStorage.removeItem(pendingKey(uuid));

// el selector marca que vuelve a la edición; la edición lo consume
export const markReturning = (uuid) => sessionStorage.setItem(returningKey(uuid), '1');
export function consumeReturning(uuid) {
    const was = sessionStorage.getItem(returningKey(uuid)) === '1';
    sessionStorage.removeItem(returningKey(uuid));
    return was;
}

export const normalizeFromServer = (cp) => ({
    ...cp,
    transitTime: cp.transitTime ?? cp.minutesToReach ?? 3,
    active: cp.active !== false,
});

// activos numerados 1..n, inactivos a continuación (así nunca chocan los números)
export function cleanForStorage(list) {
    const clean = (cp) => ({
        externalId: cp.externalId || null,
        name: String(cp.name ?? '').trim(),
        description: cp.description || '',
        latitude: cp.latitude,
        longitude: cp.longitude,
        stayTime: toInt(cp.stayTime, 5),
        transitTime: toInt(cp.transitTime, 3),
        active: cp.active !== false,
    });
    const items = list.map(clean);
    const ordered = [...items.filter(c => c.active), ...items.filter(c => !c.active)];
    return ordered.map((c, i) => ({ ...c, checkpointOrder: i + 1 }));
}

export const hasActive = (list) => list.some(cp => cp.active !== false);

export const toPayload = (list) => list.map(cp => ({
    externalId: cp.externalId ?? null,
    name: cp.name,
    description: cp.description || '',
    latitude: cp.latitude,
    longitude: cp.longitude,
    checkpointOrder: cp.checkpointOrder,
    stayTime: toInt(cp.stayTime, 5),
    minutesToReach: toInt(cp.transitTime ?? cp.minutesToReach, 3),
    active: cp.active !== false,
}));