package com.gscorp.dv1.operations.shifts.infrastructure.projections;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.gscorp.dv1.enums.ShiftStatus;

public interface ShiftViewProjection {
    UUID getExternalId();
    LocalDate getShiftDate();
    OffsetDateTime getStartTs();
    OffsetDateTime getEndTs();
    OffsetDateTime getStartExecutionTs();
    OffsetDateTime getEndExecutionTs();
    ShiftStatus getStatus();
    Long getSiteId();
    String getSiteName();
    String getSiteTimeZone();
    BigDecimal getSiteLat();
    BigDecimal getSiteLon();
    String getZoneName();
    String getEmployeeName();
    String getEmployeeFatherSurname();
    String getEmployeePhotoUrl();
    String getPositionName();
    UUID getUserExternalId();
}
