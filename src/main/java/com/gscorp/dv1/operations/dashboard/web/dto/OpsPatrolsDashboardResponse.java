package com.gscorp.dv1.operations.dashboard.web.dto;

import java.util.List;

import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;

public record OpsPatrolsDashboardResponse (
    List<PatrolPlannedCountDto> patrolPlannedCounts
){
    
}
