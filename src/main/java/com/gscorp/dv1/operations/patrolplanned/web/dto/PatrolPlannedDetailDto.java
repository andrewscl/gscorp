package com.gscorp.dv1.operations.patrolplanned.web.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.web.dto.out.CheckpointRowDto;

public record PatrolPlannedDetailDto (
        UUID externalId,
        String patrolName,
        String siteName,
        BigDecimal siteLat,
        BigDecimal siteLon,
        // fecha y hora: los mismos tipos que ya tiene la proyección
        String state,
        UUID executionExternalId,
        OffsetDateTime startedAt,
        OffsetDateTime endedAt,
        List<CheckpointRowDto> checkpoints)
{}
