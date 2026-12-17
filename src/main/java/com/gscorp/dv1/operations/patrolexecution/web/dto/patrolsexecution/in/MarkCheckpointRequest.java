package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.in;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record MarkCheckpointRequest (
    @NotNull @DecimalMin("-90")  @DecimalMax("90")  Double latitude,
    @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
    @NotNull @PositiveOrZero Double accuracyM,
    OffsetDateTime clientTs,
    @Size(max = 255) String notes,
    @PositiveOrZero Integer stayMinutes
){}
