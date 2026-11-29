import { createDashboard } from '../../lib/dashboard-runtime';
import { OpsPatrolsDashboardService } from '../../services/ops-dashboard-service';
import type { OpsPatrolsDashboardResponse } from '../../types/operations/patrols/ops-patrols-dashboard-response';
import { initPatrolsComplianceDonut } from '../../charts/patrols/patrols-compliance-donut';

const ROOT_SELECTOR = '#ops-patrols-dashboard-root';

export async function init({ container }: { container: HTMLElement }) {
    const service = new OpsPatrolsDashboardService();
    const zoneId = Intl.DateTimeFormat().resolvedOptions().timeZone;

    return createDashboard<OpsPatrolsDashboardResponse>(container, {
        rootSelector: ROOT_SELECTOR,
        logPrefix: '[Ops Patrols Dashboard]',
        fetchMetrics: () => service.getOpsPatrolsDashboardMetrics(),
        charts: [
            {
                init: initPatrolsComplianceDonut,
                selector: '#ops-patrols-compliance-donut-chart',
                extract: (data) => data.patrolPlannedCounts,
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

