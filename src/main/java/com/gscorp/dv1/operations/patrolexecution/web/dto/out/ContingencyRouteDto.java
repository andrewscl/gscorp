package com.gscorp.dv1.operations.patrolexecution.web.dto.out;

import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.infrastructure.projections.ContingencyRow;

public record ContingencyRouteDto (
    UUID patrolExternalId,
    String name,
    String description,
    int checkpointCount
){
    public static ContingencyRouteDto fromProjection(ContingencyRow row) {
        if (row == null) return null;
        return new ContingencyRouteDto(
            row.getPatrolExternalId(),
            row.getName(),
            row.getDescription(),
            row.getCheckpointCount()
        );
    }
}
