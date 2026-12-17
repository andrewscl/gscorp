import { fetchWithAuth } from "../../../../auth.js";

export const el = (tag, cls, text) => {
    const n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text != null) n.textContent = text;
    return n;
};

export const fmtTime = (iso) => iso
    ? new Date(iso).toLocaleTimeString('es-CL', { hour: '2-digit', minute: '2-digit', hour12: false })
    : '—';

export const fmtDateTime = (iso) => iso
    ? new Date(iso).toLocaleString('es-CL', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit', hour12: false })
    : '—';

export async function api(path, { headers, ...options } = {}) {
    const res = await fetchWithAuth(`/api/patrol-executions${path}`, {
        ...options,
        headers: {
            Accept: 'application/json',
            ...(options.body ? { 'Content-Type': 'application/json' } : {}),
            ...headers,
        },
    });
    if (res.status === 401) throw Object.assign(new Error('Tu sesión expiró.'), { status: 401 });
    if (res.status === 204) return null;                       // "sin contenido": no hay nada que leer
    const raw = await res.text();
    let data = {};
    if (raw) {
        try { data = JSON.parse(raw); } catch { data = { message: raw}; }
    }
    if (!res.ok) {
        const err = new Error(data.message || data.error || `No se pudo completar la acción (${res.status}).`);
        err.status = res.status;
        throw err;
    }
    return data;
}
