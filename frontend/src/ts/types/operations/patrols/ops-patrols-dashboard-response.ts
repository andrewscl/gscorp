import type { PatrolPlannedCountDto } from "./patrol-planned-count-dto";
import type { PatrolSiteCountDto } from "./patrol-site-count-dto";

export interface OpsPatrolsDashboardResponse {
    patrolPlannedCounts: PatrolPlannedCountDto[];
    patrolSiteCounts: PatrolSiteCountDto[];
}
