package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.out;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PatrolExecutionViewDto (
    UUID externalId,
    String status,
    String patrolName,
    String siteName,
    OffsetDateTime startedAt,
    OffsetDateTime serverNow,
    double maxDistanceMeters,
    int marked,
    int total,
    List<CheckpointRowDto> checkpoints
){
    
}
