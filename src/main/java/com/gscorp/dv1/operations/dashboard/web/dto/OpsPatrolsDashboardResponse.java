package com.gscorp.dv1.operations.dashboard.web.dto;

import java.util.List;

import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolSiteCountDto;

public record OpsPatrolsDashboardResponse (
    List<PatrolPlannedCountDto> patrolPlannedCounts,
    List<PatrolSiteCountDto> patrolSiteCounts
){
    
}
