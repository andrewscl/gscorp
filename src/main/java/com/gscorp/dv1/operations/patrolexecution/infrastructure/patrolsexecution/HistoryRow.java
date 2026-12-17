package com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.gscorp.dv1.enums.PatrolExecutionStatus;

public interface HistoryRow {
    UUID getExecutionExternalId();
    String getPatrolName();
    OffsetDateTime getStartedAt();
    OffsetDateTime getEndedAt();
    PatrolExecutionStatus getStatus();
    int getMarked();
    int getTotal();
    boolean getFree();
    String getExecutedBy();
}
