package com.gscorp.dv1.operations.patrolexecution.web.dto.out;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.gscorp.dv1.enums.PatrolExecutionStatus;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.projections.HistoryRow;

public record HistoryItemDto (
    UUID executionExternalId,
    String patrolName,
    OffsetDateTime startedAt,
    OffsetDateTime endedAt,
    PatrolExecutionStatus status,
    int marked,
    int total,
    boolean free,
    String executedBy
){
    public static HistoryItemDto fromProjection(HistoryRow p) {
        return new HistoryItemDto(
            p.getExecutionExternalId(),
            p.getPatrolName(),
            p.getStartedAt(),
            p.getEndedAt(),
            p.getStatus(),
            p.getMarked(),
            p.getTotal(),
            p.getFree(),
            p.getExecutedBy()
        );
    }
}
