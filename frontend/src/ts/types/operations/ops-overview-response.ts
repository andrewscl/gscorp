import type { ShiftsCountDto } from '../../types/ops-dashboard-types';
import type { PatrolPlannedCountDto } from './patrols/patrol-planned-count-dto';

export interface OpsOverviewResponse {
    shiftsCountLast24Hours: ShiftsCountDto[];
    shiftsCountNext24Hours: ShiftsCountDto[];
    patrolsCountLast24Hours?: PatrolPlannedCountDto[];
}
