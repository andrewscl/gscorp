package com.gscorp.dv1.operations.patrolplanned.web.dto;

import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlanned;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedProjection;
import com.gscorp.dv1.operations.sites.infrastructure.Site;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

public record PatrolPlannedDto (
    UUID externalId,
    LocalDate plannedDate,
    OffsetDateTime startTs,
    LocalTime startTime,
    String siteName,
    UUID siteExternalId
){
    public static PatrolPlannedDto fromEntity(PatrolPlanned entity) {
        if (entity == null) return null;
        Site site = entity.getPatrol().getSite();
        ZoneId zoneId = ZoneId.of(site.getTimeZone().toString());
        return new PatrolPlannedDto(
            entity.getExternalId(),
            entity.getPlannedDate(),
            entity.getStartTs(),
            entity.getStartTs().atZoneSameInstant(zoneId).toLocalTime(),
            entity.getPatrol().getSite().getName(),
            entity.getPatrol().getSite().getExternalId()
        );
    }

    public static PatrolPlannedDto fromProjection(PatrolPlannedProjection projection) {
        if (projection == null) return null;
        return new PatrolPlannedDto(
            projection.getExternalId(),
            projection.getPlannedDate(),
            projection.getStartTs(),
            projection.getStartTs().atZoneSameInstant(ZoneId.of(projection.getSiteTimeZone())).toLocalTime(),
            projection.getSiteName(),
            projection.getSiteExternalId()
        );
    }

    static ZoneId zoneOf(String timeZone) {
        return ZoneId.of(timeZone);
    }
}
