import { ChartController } from "../types/chart-types";
import { mkChart } from "../lib/echarts-setup";

export type ChartRegistration<TRes> = {
    init: (selector: string, opts: { mkChart: typeof mkChart }) =>
        Promise<ChartController<any> | null> | ChartController<any> | null
    selector: string;
    extract: (res: TRes) => unknown;
};

export type DashboardConfig<TRes> = {
    rootSelector: string;
    logPrefix: string;
    refreshMs?: number;
    fetchMetrics: (signal: AbortSignal) => Promise<TRes>;
    charts: ChartRegistration<TRes>[];
};

type RegisteredChart<TRes> = {
    ctrl: ChartController<any>;
    extract: (res: TRes) => unknown;
}

const DEFAULT_REFRESH_MS = 5 * 60 * 1000;

export async function createDashboard<TRes>(
    container: HTMLElement,
    cfg: DashboardConfig<TRes>
) {
    const LOG = cfg.logPrefix;
    const refreshMs = cfg.refreshMs ?? DEFAULT_REFRESH_MS;

    const root = (container.querySelector(cfg.rootSelector) as HTMLElement | null) ?? container;
    if (root.dataset.echartsInit === '1') return () => {};
    root.dataset.echartsInit = '1';
    
    const registeredCharts: RegisteredChart<TRes>[] = [];
    const pending = new Set<ChartController<any>>();
    const ac = new AbortController();
    let disposed = false;
    let inFlight = false;
    let refreshTimer: number | undefined;
    let rafId: number | null = null;

    window.addEventListener('beforeunload', cleanup, { signal: ac.signal });
    document.addEventListener('fragment:will-unload', cleanup, { signal: ac.signal });

    const ro = new ResizeObserver((entries) => {
        for (const entry of entries) {
            const rc = registeredCharts.find(r => r.ctrl.container === entry.target);
            if (rc) pending.add(rc.ctrl);
        }
        if (rafId !== null) return;
        rafId = requestAnimationFrame(() => {
            rafId = null;
            pending.forEach(c => {
                try {
                    c.chart?.resize();
                } catch (err) {
                    console.debug(`${LOG} resize falló`, err);
                }
            });
            pending.clear();
        });
    });

    async function registerChart(reg: ChartRegistration<TRes>) {
        try {
            const ctrl = await reg.init(reg.selector, { mkChart });
            if (disposed) {
                try { ctrl?.destroy?.(); ctrl?.stop?.(); ctrl?.chart?.dispose(); } catch {} 
                return; 
            }
            if (!ctrl) return;
            registeredCharts.push({ ctrl, extract: reg.extract });
            if (ctrl.container) ro.observe(ctrl.container);
        } catch (e) {
            console.error(`${LOG} no se pudo inicializar '${reg.selector}':`, e);
        }
    }

    function cleanup() {
        if (disposed) return;
        disposed = true;
        window.clearInterval(refreshTimer);
        if(rafId !== null) { cancelAnimationFrame(rafId); rafId = null; }
        ro.disconnect();
        ac.abort();
        pending.clear();

        registeredCharts.forEach(({ ctrl }) => {
            try { ctrl.stop?.(); } catch (e) { console.debug(`${LOG} stop`, e); }
            try { ctrl.destroy?.(); } catch (e) { console.debug(`${LOG} destroy`, e); }
            try { ctrl.chart?.dispose(); } catch (e) { console.debug(`${LOG} dispose`, e); }
        });
        registeredCharts.length = 0;
        root.dataset.echartsInit = '0';
    }

    async function loadAndDistributeMetrics() {
        if (inFlight || disposed) return;
        inFlight = true;
        try {
            const metrics = await cfg.fetchMetrics(ac.signal);
                if (disposed) return;
                const results = await Promise.allSettled(
                    registeredCharts.map(async ({ ctrl, extract}) => 
                        ctrl.render?.(extract(metrics)))
                );
                results.forEach(r => {
                    if (r.status === 'rejected')
                        console.warn(`${LOG} Error al renderizar gráfico:`, r.reason);
                });
            } catch (e) {
                if (disposed) return;
                console.error(`${LOG} Error al obtener métricas consolidadas:`, e);
            } finally {
                inFlight = false;
            }
    }

    function startTimer() {
        window.clearInterval(refreshTimer);
        refreshTimer = window.setInterval(loadAndDistributeMetrics, refreshMs);
    }

    try {
        await Promise.all(cfg.charts.map(registerChart));
        await loadAndDistributeMetrics();
        if (disposed) return cleanup;
        startTimer();
        document.addEventListener('visibilitychange', () => {
            if(document.visibilityState === 'hidden') {
                window.clearInterval(refreshTimer);
            } else if(!disposed) {
                void loadAndDistributeMetrics();
                window.clearInterval(refreshTimer);
                startTimer();
            }
        }, { signal: ac.signal });

    } catch (e) {
        console.error(`${LOG} Error al inicializar el dashboard:`, e);
        cleanup();
    }
    return cleanup;
}
