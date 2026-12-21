import { navigateTo } from "../../../navigation-handler.js";
import { fetchWithAuth } from "../../../auth.js";
import { createPatrolMap } from "../../mobile/ops/patrol-exe/patrol-map.js";

const qs  = (s) => document.querySelector(s);

const state = { map: null };

async function loadDetail() {
    const id = qs('#patrolPlannedExternalId').value;
    const r = await fetchWithAuth(`/api/patrols-planned/${id}`, { headers: { Accept: 'application/json' } });
    if (!r.ok) throw new Error('No se pudo cargar la ronda.');
    return r.json();
}

async function startMap(detail) {
    const m = await createPatrolMap('map', googleMapsConfig.apiKey);
    if (!qs('#map')) { m.destroy(); return; }        // el usuario ya salió de la pantalla
    state.map = m;
    m.setCheckpoints(detail.checkpoints);
}

(async function init () {

    qs('.btn-secondary')?.addEventListener('click', () => navigateTo('/private/patrols-planned/list'));
    document.addEventListener('fragment:will-unload', () => {
        state.map?.destroy(); state.map = null;
    }, { once: true });

    try {
        const detail = await loadDetail();
        await startMap(detail);
    } catch (e) {
        console.error('[view-patrol-planned]', e);
    }

})();