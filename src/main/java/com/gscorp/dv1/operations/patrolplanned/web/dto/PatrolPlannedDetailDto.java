package com.gscorp.dv1.operations.patrolplanned.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.web.dto.out.CheckpointRowDto;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedDetailProjection;

public record PatrolPlannedDetailDto(
        UUID externalId,
        String patrolName,
        String siteName,
        BigDecimal siteLat,
        BigDecimal siteLon,
        LocalDate plannedDate,
        LocalTime startTime,
        List<CheckpointRowDto> checkpoints)
{
        public static PatrolPlannedDetailDto fromProjection(PatrolPlannedDetailProjection p,
                                                        List<CheckpointRowDto> points) {
        ZoneId zone = PatrolPlannedDto.zoneOf(p.getSiteTimeZone());
        return new PatrolPlannedDetailDto(
                p.getExternalId(),
                p.getPatrolName(),
                p.getSiteName(),
                p.getSiteLat(),
                p.getSiteLon(),
                p.getPlannedDate(),
                p.getStartTs().atZoneSameInstant(zone).toLocalTime(),
                points);
        }
}
