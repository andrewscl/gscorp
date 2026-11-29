import { createDashboard } from '../../lib/dashboard-runtime';
import { OpsDashboardService } from '../../services/ops-dashboard-service';
import type { OpsOverviewResponse } from '../../types/operations/ops-overview-response';
import { initShiftsPlannedDonut } from '../../charts/shifts/shifts-planned-donut';
import { initShiftsCoverageDonut } from '../../charts/shifts/shifts-coverage-donut';
import { initPatrolsComplianceDonut } from '../../charts/patrols/patrols-compliance-donut';

const ROOT_SELECTOR = '#ops-dashboard-root';

export async function init({ container }: { container: HTMLElement }) {
    const service = new OpsDashboardService();
    const zoneId = Intl.DateTimeFormat().resolvedOptions().timeZone;
    
    return createDashboard<OpsOverviewResponse  >(container, {
        rootSelector: ROOT_SELECTOR,
        logPrefix: '[Ops Dashboard]',
        fetchMetrics: () => service.getOpsDashboardMetrics(zoneId),
        charts: [
            {
                init: initShiftsPlannedDonut,
                selector: '#ops-summary-planned-donut-chart',
                extract: (data) => data.shiftsCountNext24Hours,
            },
            {
                init: initShiftsCoverageDonut,
                selector: '#ops-summary-coverage-donut-chart',
                extract: (data) => data.shiftsCountLast24Hours,
            },
            {
                init: initPatrolsComplianceDonut,
                selector: '#ops-summary-patrols-compliance-donut-chart',
                extract: (data) => data.patrolsCountLast24Hours,
            },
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

