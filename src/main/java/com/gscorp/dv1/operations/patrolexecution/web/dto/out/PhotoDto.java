package com.gscorp.dv1.operations.patrolexecution.web.dto.out;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PhotoDto (
        UUID externalId,
        String kind,
        UUID checkpointExternalId,   // null si la foto es de ronda o de incidente
        OffsetDateTime takenAt
) {}
