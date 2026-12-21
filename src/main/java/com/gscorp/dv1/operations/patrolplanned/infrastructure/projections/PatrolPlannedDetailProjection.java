package com.gscorp.dv1.operations.patrolplanned.infrastructure.projections;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public interface PatrolPlannedDetailProjection {
    UUID getExternalId();
    Long getPatrolId();            // para buscar los puntos de control
    String getPatrolName();
    String getSiteName();
    String getSiteTimeZone();
    BigDecimal getSiteLat();
    BigDecimal getSiteLon();
    LocalDate getPlannedDate();
    OffsetDateTime getStartTs();
    OffsetDateTime getCancelledAt();
}
