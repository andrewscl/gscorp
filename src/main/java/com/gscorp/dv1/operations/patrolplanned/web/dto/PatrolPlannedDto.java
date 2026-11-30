package com.gscorp.dv1.operations.patrolplanned.web.dto;

import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlanned;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedProjection;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.LocalTime;
import java.util.UUID;

public record PatrolPlannedDto (
    UUID externalId,
    LocalDate plannedDate,
    OffsetDateTime startTs,
    LocalTime startTime,
    String siteName
){
    public static PatrolPlannedDto fromEntity(PatrolPlanned entity) {
        if (entity == null) return null;
        return new PatrolPlannedDto(
            entity.getExternalId(),
            entity.getPlannedDate(),
            entity.getStartTs(),
            entity.getStartTs().toLocalTime(),
            entity.getPatrol().getSite().getName()
        );
    }

    public static PatrolPlannedDto fromProjection(PatrolPlannedProjection projection) {
        if (projection == null) return null;
        return new PatrolPlannedDto(
            projection.getExternalId(),
            projection.getPlannedDate(),
            projection.getStartTs(),
            projection.getStartTs().toLocalTime(),
            projection.getSiteName()
        );
    }
}
