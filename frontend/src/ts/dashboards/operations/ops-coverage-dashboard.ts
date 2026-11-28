import { createDashboard } from '../../lib/dashboard-runtime';
import { OpsCoverageDashboardService } from '../../services/ops-dashboard-service';
import type { OpsCoverageDashboardResponse } from '../../types/ops-dashboard-types';
import { initShiftCoverageIngressDonuts } from '../../charts/shifts/shifts-coverage-ingress-donut';
import { initShiftsCoverageDonut } from '../../charts/shifts/shifts-coverage-donut';
import { initSiteCoverageBarChart } from '../../charts/site-coverage/site-coverage-bar-chart';


const ROOT_SELECTOR = '#ops-coverage-dashboard-root';

export async function init({ container }: { container: HTMLElement }) {
    const service = new OpsCoverageDashboardService();
    const zoneId = Intl.DateTimeFormat().resolvedOptions().timeZone;

    return createDashboard<OpsCoverageDashboardResponse>(container, {
        rootSelector: ROOT_SELECTOR,
        logPrefix: '[Ops Coverage Dashboard]',
        fetchMetrics: () => service.getOpsCoverageDashboardMetrics(zoneId),
        charts: [
            {
                init: initShiftsCoverageDonut,
                selector: '#ops-summary-coverage-donut-chart',
                extract: (data) => data.shiftsCountLast24Hours,
            },
            {
                init: initShiftCoverageIngressDonuts,
                selector: '#shifts-coverage-ingress-donut',
                extract: (data) => data.shiftsCountLast24Hours,
            },
            {
                init: initSiteCoverageBarChart,
                selector: '#site-coverage-bar-chart',
                extract: (data) => data.projectSiteShiftsSummary,
            }
        ],
    });

}


function boot() {
    const root = document.querySelector<HTMLElement>(ROOT_SELECTOR);
    if (root) void init({ container: root });
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot, { once: true });
} else {
    boot();
}

