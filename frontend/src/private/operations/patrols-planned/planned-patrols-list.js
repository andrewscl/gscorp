import { fetchWithAuth } from "../../../auth.js";
import { displayAlert } from "../../../shared/display-alert.js";

const qs = (s) => document.querySelector(s);
const alertError = qs('.alert-error');

const ppState = { page: 0, pages: 1, controller: null };

const searchPatrolsPlanned = async (page = 0) => {
    ppState.controller?.abort();                       // descarta la búsqueda anterior
    const ctrl = (ppState.controller = new AbortController());

    const params = new URLSearchParams({ page: String(page) });
    const from = qs('#filter-from')?.value.trim();
    const to = qs('#filter-to')?.value.trim();
    const site = qs('#filter-patrol-sites')?.value.trim();
    if (from) params.set('from', from);
    if (to) params.set('to', to);
    if (site) params.set('site', site);
    if (from && to && from > to) {
        displayAlert(alertError, 'La fecha "Desde" no puede ser posterior a "Hasta".');
        return;
    }
    try {
        const res = await fetchWithAuth(`/private/patrols-planned/search?${params}`, {
            credentials: 'same-origin',
            signal: ctrl.signal,
        });
        if (!res.ok) throw new Error(`HTTP ${res.status}`);

        const tBody = qs('.hs-table-container .table tbody');
        if (tBody) tBody.innerHTML = await res.text();

        const total = parseInt(qs('#sync-patrols-planned-count')?.value, 10) || 0;
        ppState.pages = parseInt(qs('#sync-patrols-planned-pages')?.value, 10) || 1;
        ppState.page = page;

        const counter = qs('.count');
        if (counter) counter.textContent = `${total} ronda${total === 1 ? '' : 's'}`;
        qs('#pp-page-label').textContent = `Página ${page + 1} de ${ppState.pages}`;
        qs('#pp-prev').disabled = page <= 0;
        qs('#pp-next').disabled = page + 1 >= ppState.pages;
    } catch (err) {
        if (err.name === 'AbortError') return;         // fue reemplazada por otra búsqueda
        console.error('No se pudo cargar el listado de rondas:', err);
        displayAlert(alertError, 'No se pudo cargar el listado de rondas.');
    }
};

(function init () {

qs('#filter-from')?.addEventListener('change', () => searchPatrolsPlanned(0));
qs('#filter-to')?.addEventListener('change', () => searchPatrolsPlanned(0));
qs('#filter-patrol-sites')?.addEventListener('change', () => searchPatrolsPlanned(0));
qs('#searchPatrolsBtn')?.addEventListener('click', () => searchPatrolsPlanned(0));
qs('#pp-prev')?.addEventListener('click', () => searchPatrolsPlanned(ppState.page - 1));
qs('#pp-next')?.addEventListener('click', () => searchPatrolsPlanned(ppState.page + 1));
document.addEventListener('fragment:will-unload', () => ppState.controller?.abort(), { once: true });

searchPatrolsPlanned(0);

  // El clic en la fila lo resuelve el router global (data-path).
  // Aquí solo se agrega el teclado: Enter sobre una fila equivale a un clic.
  qs('.patrols-planned-table')?.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && e.target.matches('tr[data-path]')) e.target.click();
  });

})();