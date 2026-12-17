package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CheckpointRowDto (
    UUID checkpointExternalId,
    int order,
    String name,
    String description,
    BigDecimal latitude,
    BigDecimal longitude,
    OffsetDateTime expectedArrival,
    OffsetDateTime arrivalTime,
    Double distanceM,
    Boolean locationOk
){
    
}
