package com.gscorp.dv1.operations.patrolplanned.infrastructure.projections;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface PatrolPlannedStateRow {
    Long getId();
    OffsetDateTime getStartTs();
    UUID getSiteExternalId();
    String getSiteName();
    Integer getCompleted();
    Integer getInProgress();
}
