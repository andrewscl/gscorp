package com.gscorp.dv1.operations.patrolplanned.infrastructure.projections;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface AgendaRow {
    Long getId();
    UUID getPatrolPlannedExternalId();
    String getPatrolName();
    OffsetDateTime getStartTs();
    OffsetDateTime getCancelledAt();
}
