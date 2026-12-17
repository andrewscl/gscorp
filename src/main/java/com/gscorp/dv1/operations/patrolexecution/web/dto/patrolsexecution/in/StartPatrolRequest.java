package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.in;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StartPatrolRequest (
    UUID patrolPlannedExternalId,     // si viene de la agenda
    UUID patrolExternalId,            // si es ronda libre
    OffsetDateTime clientTs,
    @NotNull @DecimalMin("-90")  @DecimalMax("90")  Double latitude,
    @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
    @Size(max = 64) String clientTimezone
){
    
}
