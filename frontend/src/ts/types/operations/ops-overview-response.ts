import type { ShiftsCountDto } from '../../types/ops-dashboard-types';

export interface OpsOverviewResponse {
    shiftsCountLast24Hours: ShiftsCountDto[];
    shiftsCountNext24Hours: ShiftsCountDto[];
}
