const BASE = '/api/patrol-executions';
const MAX_SIDE = 1600;      // lado mayor, en píxeles
const QUALITY = 0.8;        // calidad JPEG

const urls = new Map();     // photoExternalId -> URL temporal del blob

const authHeaders = () => ({ Authorization: `Bearer ${localStorage.getItem('jwt')}` });

const FALLBACK = {
    400: 'La foto no es válida.',
    413: 'La imagen es demasiado grande.',
    415: 'Formato no permitido. Usa JPG, PNG o WebP.',
};

async function httpError(r) {
    let msg = null;
    try { const b = await r.json(); msg = b.message ?? b.detail ?? null; } catch { /* sin cuerpo */ }
    return Object.assign(new Error(msg ?? FALLBACK[r.status] ?? 'No se pudo completar la operación.'),
                         { status: r.status });
}

// Redimensiona y re-codifica como JPEG. Una foto de cámara (3-6 MB) queda en ~300-500 KB.
export async function compressImage(file) {
    const bitmap = await createImageBitmap(file);
    const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
    const w = Math.round(bitmap.width * scale);
    const h = Math.round(bitmap.height * scale);

    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    canvas.getContext('2d').drawImage(bitmap, 0, 0, w, h);
    bitmap.close();

    const blob = await new Promise((res) => canvas.toBlob(res, 'image/jpeg', QUALITY));
    if (!blob) throw new Error('No se pudo procesar la imagen.');
    return blob;
}

export async function uploadPhoto(executionId, kind, blob, checkpointId = null) {
    const fd = new FormData();
    fd.append('kind', kind);
    if (checkpointId) fd.append('checkpointId', checkpointId);
    fd.append('photo', blob, 'foto.jpg');
    const r = await fetch(`${BASE}/${executionId}/photos`, {
        method: 'POST', headers: authHeaders(), body: fd,
    });
    if (!r.ok) throw await httpError(r);
    return r.json();
}

export async function listPhotos(executionId) {
    const r = await fetch(`${BASE}/${executionId}/photos`, { headers: authHeaders() });
    if (!r.ok) throw await httpError(r);
    return r.json();
}

export async function fetchPhotoUrl(executionId, photoId) {
    if (urls.has(photoId)) return urls.get(photoId);
    const r = await fetch(`${BASE}/${executionId}/photos/${photoId}`, { headers: authHeaders() });
    if (!r.ok) throw await httpError(r);
    const url = URL.createObjectURL(await r.blob());
    urls.set(photoId, url);
    return url;
}

export function revokePhotoUrls() {
    urls.forEach((u) => URL.revokeObjectURL(u));
    urls.clear();
}