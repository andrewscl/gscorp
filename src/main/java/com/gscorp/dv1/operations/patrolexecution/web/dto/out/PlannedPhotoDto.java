package com.gscorp.dv1.operations.patrolexecution.web.dto.out;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionPhoto;

public record PlannedPhotoDto (
    UUID externalId, String kind, Integer checkpointOrder, OffsetDateTime takenAt
){
    public static PlannedPhotoDto of(PatrolExecutionPhoto ph) {
        return new PlannedPhotoDto(
                ph.getExternalId(),
                ph.getKind().name(),
                ph.getCheckpointExecution() == null ? null : ph.getCheckpointExecution().getCheckpointOrder(),
                ph.getTakenAt());
    }
}
