package com.gscorp.dv1.operations.patrolplanned.infrastructure.projections;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public interface PatrolPlannedProjection {

    UUID getExternalId();
    LocalDate getPlannedDate();
    OffsetDateTime getStartTs();
    String getSiteTimeZone();
    String getSiteName();
    UUID getSiteExternalId();
    Long getId();
    String getPatrolName();
    OffsetDateTime getCancelledAt();
}
