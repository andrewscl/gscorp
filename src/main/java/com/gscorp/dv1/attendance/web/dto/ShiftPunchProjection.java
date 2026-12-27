package com.gscorp.dv1.attendance.web.dto;

import java.time.OffsetDateTime;

public interface ShiftPunchProjection {
    OffsetDateTime getTs();
    String getAction();
    Double getLat();
    Double getLon();
}
