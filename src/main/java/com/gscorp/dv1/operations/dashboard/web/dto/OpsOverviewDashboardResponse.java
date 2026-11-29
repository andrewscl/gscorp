package com.gscorp.dv1.operations.dashboard.web.dto;

import com.gscorp.dv1.operations.shifts.web.dto.statistics.ShiftsCountDto;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;

import java.util.List;

public record OpsOverviewDashboardResponse (
    List<ShiftsCountDto> shiftsCountLast24Hours,
    List<ShiftsCountDto> shiftsCountNext24Hours,
    List<PatrolPlannedCountDto> patrolsCountLast24Hours
){}
