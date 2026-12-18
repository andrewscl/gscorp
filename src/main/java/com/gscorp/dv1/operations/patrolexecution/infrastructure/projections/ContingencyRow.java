package com.gscorp.dv1.operations.patrolexecution.infrastructure.projections;
import java.util.UUID;
public interface ContingencyRow {
    UUID getPatrolExternalId();
    String getName();
    String getDescription();
    int getCheckpointCount();
}
