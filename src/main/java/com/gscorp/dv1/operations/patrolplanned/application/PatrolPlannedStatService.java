package com.gscorp.dv1.operations.patrolplanned.application;

import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;
import com.gscorp.dv1.operations.dashboard.web.dto.OpsPatrolsDashboardResponse; 

import java.util.List;

public interface PatrolPlannedStatService {

    List<PatrolPlannedCountDto> getPatrolCountsLast24Hours();

    OpsPatrolsDashboardResponse getPatrolsDashboardLast24Hours();
}
