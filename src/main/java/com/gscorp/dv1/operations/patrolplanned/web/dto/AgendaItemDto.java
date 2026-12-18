package com.gscorp.dv1.operations.patrolplanned.web.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AgendaItemDto (
    UUID patrolPlannedExternalId,
    String patrolName,
    OffsetDateTime startTs,
    String state,          // código: SCHEDULED, IN_WINDOW, MISSED...
    String stateLabel,     // texto para mostrar
    boolean canStart
){
    
}
