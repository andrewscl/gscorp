package com.gscorp.dv1.operations.patrolplanned.infrastructure.projections;

import java.time.OffsetDateTime;

public interface PatrolPlannedStateRow {
    Long getId();
    OffsetDateTime getStartTs();
    Integer getCompleted();
    Integer getInProgress();
}
