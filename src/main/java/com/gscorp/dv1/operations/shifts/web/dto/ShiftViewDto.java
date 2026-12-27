package com.gscorp.dv1.operations.shifts.web.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import java.time.LocalDate;

public record ShiftViewDto (
        UUID externalId,
        LocalDate shiftDate,
        OffsetDateTime startTs,
        OffsetDateTime endTs,
        String timeZone,             // zona del sitio: el front muestra las horas en ella
        ShiftViewState state,
        String siteName,
        String zoneName,
        BigDecimal siteLat,
        BigDecimal siteLon,
        double geofenceMeters,
        Guard guard,                 // null si no hay guardia asignado
        Mark checkIn,                // null si no marcó
        Mark checkOut
){
    public record Guard(String name, String position, String photoUrl) {}

    /** lat, lon y distanceM vienen null si el turno tiene la hora pero no se encontró la marcación. */
    public record Mark(OffsetDateTime ts, Double lat, Double lon, Double distanceM) {}
}
