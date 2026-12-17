package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.in;

import jakarta.validation.constraints.Size;

public record FinishPatrolRequest (
    @Size(max = 255) String reason
){}
