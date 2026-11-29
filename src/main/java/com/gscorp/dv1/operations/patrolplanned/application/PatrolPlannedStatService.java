package com.gscorp.dv1.operations.patrolplanned.application;

import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;

import java.util.List;

public interface PatrolPlannedStatService {
    List<PatrolPlannedCountDto>
                        getPatrolCountsLast24Hours();
}
