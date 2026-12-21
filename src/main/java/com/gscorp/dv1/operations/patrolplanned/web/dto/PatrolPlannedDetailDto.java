package com.gscorp.dv1.operations.patrolplanned.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import com.gscorp.dv1.enums.RoundState;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PlannedCheckpointDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PlannedPhotoDto;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedDetailProjection;

public record PatrolPlannedDetailDto(
        UUID externalId,
        String patrolName,
        String siteName,
        BigDecimal siteLat,
        BigDecimal siteLon,
        LocalDate plannedDate,
        LocalTime startTime,
        RoundState state,
        ExecutionInfo execution,
        List<PlannedCheckpointDto> checkpoints,
        List<PlannedPhotoDto> photos
)
{
        public record ExecutionInfo(UUID externalId, OffsetDateTime startedAt, OffsetDateTime endedAt,
                                String performedBy, String performerPhotoUrl) {}

        public static PatrolPlannedDetailDto fromProjection(
        PatrolPlannedDetailProjection p, RoundState state, ExecutionInfo execution, List<PlannedCheckpointDto> points, List<PlannedPhotoDto> photos) {
        ZoneId zone = PatrolPlannedDto.zoneOf(p.getSiteTimeZone());
        return new PatrolPlannedDetailDto(
                p.getExternalId(),
                p.getPatrolName(),
                p.getSiteName(),
                p.getSiteLat(),
                p.getSiteLon(),
                p.getPlannedDate(),
                p.getStartTs().atZoneSameInstant(zone).toLocalTime(),
                state,
                execution,
                points,
                photos);
        }
}
