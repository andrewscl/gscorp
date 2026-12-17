package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.out;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.gscorp.dv1.enums.PatrolExecutionStatus;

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
    
}
