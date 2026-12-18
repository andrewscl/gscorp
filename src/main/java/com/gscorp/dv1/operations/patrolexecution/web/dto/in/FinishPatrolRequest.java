package com.gscorp.dv1.operations.patrolexecution.web.dto.in;

import jakarta.validation.constraints.Size;

public record FinishPatrolRequest (
    @Size(max = 255) String reason
){}
