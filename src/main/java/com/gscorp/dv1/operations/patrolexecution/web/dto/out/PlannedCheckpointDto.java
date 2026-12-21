package com.gscorp.dv1.operations.patrolexecution.web.dto.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpoint;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution.CheckpointExecution;

public record PlannedCheckpointDto (
        UUID checkpointExternalId, Integer order, String name, String description,
        BigDecimal latitude, BigDecimal longitude,
        OffsetDateTime arrivalTime, OffsetDateTime expectedArrival,
        Double distanceM, String notes
){
    public static PlannedCheckpointDto of(PatrolCheckpoint c, CheckpointExecution ce) {
        return new PlannedCheckpointDto(
                c.getExternalId(), c.getCheckpointOrder(), c.getName(), c.getDescription(),
                c.getLatitude(), c.getLongitude(),
                ce == null ? null : ce.getArrivalTime(),
                ce == null ? null : ce.getExpectedArrival(),
                ce == null ? null : ce.getDistanceM(),
                ce == null ? null : ce.getNotes());
    }
}
