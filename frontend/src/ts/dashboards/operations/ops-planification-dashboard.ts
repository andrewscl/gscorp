import { createDashboard } from '../../lib/dashboard-runtime';
import { OpsPlanDashboardService } from '../../services/ops-dashboard-service';
import type { OpsPlanDashboardResponse } from '../../types/ops-dashboard-types';
import { initShiftsPlannedIngressDonut } from '../../charts/shifts/shifts-planned-ingress-donut';
import { initShiftsPlannedDonut } from '../../charts/shifts/shifts-planned-donut';
import { initSitePlannedBarChart } from '../../charts/site-coverage/site-planned-bar-chart';


const ROOT_SELECTOR = '#ops-plan-dashboard-root';

export async function init({ container }: { container: HTMLElement }) {
    const service = new OpsPlanDashboardService();
    const zoneId = Intl.DateTimeFormat().resolvedOptions().timeZone;

    return createDashboard<OpsPlanDashboardResponse>(container, {
        rootSelector: ROOT_SELECTOR,
        logPrefix: '[Ops Plan Dashboard]',
        fetchMetrics: () => service.getOpsPlanDashboardMetrics(zoneId),
        charts: [
            {
                init: initShiftsPlannedDonut,
                selector: '#ops-summary-planned-donut-chart',
                extract: (data) => data.shiftsCountNext24Hours,
            },
            {
                init: initShiftsPlannedIngressDonut,
                selector: '#shifts-planned-ingress-donut',
                extract: (data) => data.shiftsCountNext24Hours,
            },
            {
                init: initSitePlannedBarChart,
                selector: '#site-planned-bar-chart',
                extract: (data) => data.projectSiteShiftsNext24Hours,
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

