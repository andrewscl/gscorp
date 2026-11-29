import type { PatrolPlannedCountDto } from "../patrols/patrol-planned-count-dto";

export interface OpsPatrolsDashboardResponse {
    patrolPlannedCounts: PatrolPlannedCountDto[];
}
