import { fetchJson } from "../utils/api";
import type { OpsPlanDashboardResponse,
                OpsCoverageDashboardResponse } from "../types/ops-dashboard-types";
import type { OpsPatrolsDashboardResponse } from "../types/operations/patrols/ops-patrols-dashboard-response";
import type { OpsOverviewResponse } from "../types/operations/ops-overview-response";

export class OpsDashboardService {
    async getOpsDashboardMetrics(zoneIdStr?: string): Promise<OpsOverviewResponse>{
        const params = new URLSearchParams();
        if(zoneIdStr){
            params.append('zoneIdStr', zoneIdStr);
        }
        const queryString = params.toString();
        const url = queryString
            ? `/api/operations/ops-dashboard-metrics?${queryString}` 
            : '/api/operations/ops-dashboard-metrics';
        return fetchJson<OpsOverviewResponse>(url);
    }
}

export class OpsCoverageDashboardService {
    async getOpsCoverageDashboardMetrics(zoneIdStr?: string): Promise<OpsCoverageDashboardResponse>{
        const params = new URLSearchParams();
        if(zoneIdStr){
            params.append('zoneIdStr', zoneIdStr);
        }
        const queryString = params.toString();
        const url = queryString
            ? `/api/operations/ops-coverage-dashboard-metrics?${queryString}` 
            : '/api/operations/ops-coverage-dashboard-metrics';
        return fetchJson<OpsCoverageDashboardResponse>(url);
    }
}

export class OpsPlanDashboardService {
    async getOpsPlanDashboardMetrics(zoneIdStr?: string): Promise<OpsPlanDashboardResponse>{
        const params = new URLSearchParams();
        if(zoneIdStr){
            params.append('zoneIdStr', zoneIdStr);
        }
        const queryString = params.toString();
        const url = queryString
            ? `/api/operations/ops-plan-dashboard-metrics?${queryString}` 
            : '/api/operations/ops-plan-dashboard-metrics';
        return fetchJson<OpsPlanDashboardResponse>(url);
    }
}


export class OpsPatrolsDashboardService {
    async getOpsPatrolsDashboardMetrics(zoneIdStr?: string): Promise<OpsPatrolsDashboardResponse>{
        const params = new URLSearchParams();
        if(zoneIdStr){
            params.append('zoneIdStr', zoneIdStr);
        }
        const queryString = params.toString();
        const url = queryString
            ? `/api/operations/ops-patrols-dashboard-metrics?${queryString}` 
            : '/api/operations/ops-patrols-dashboard-metrics';
        return fetchJson<OpsPatrolsDashboardResponse>(url);
    }
}