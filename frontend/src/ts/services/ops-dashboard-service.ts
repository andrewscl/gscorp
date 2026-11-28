import { fetchJson } from "../utils/api";
import type { OperationsDashboardResponse,
    OpsPlanDashboardResponse,
    OpsCoverageDashboardResponse } from "../types/ops-dashboard-types";

export class OpsDashboardService {
    async getOpsDashboardMetrics(zoneIdStr?: string): Promise<OperationsDashboardResponse>{
        const params = new URLSearchParams();
        if(zoneIdStr){
            params.append('zoneIdStr', zoneIdStr);
        }
        const queryString = params.toString();
        const url = queryString
            ? `/api/operations/ops-dashboard-metrics?${queryString}` 
            : '/api/operations/ops-dashboard-metrics';
        return fetchJson<OperationsDashboardResponse>(url);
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
            ? `/api/operations/ops-dashboard-metrics?${queryString}` 
            : '/api/operations/ops-dashboard-metrics';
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
