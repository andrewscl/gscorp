package com.gscorp.dv1.operations.shifts.web.dto;

import java.time.OffsetDateTime;

import com.gscorp.dv1.enums.ShiftStatus;

public enum ShiftViewState {
    UNASSIGNED,      // aún sin guardia
    SCHEDULED,       // con guardia, todavía no empieza
    LATE,            // ya empezó y nadie ha marcado entrada
    IN_PROGRESS,
    MISSING_EXIT,    // terminó hace rato y no se marcó la salida
    COMPLETED,
    UNCOVERED,
    CANCELLED;

    private static final long EXIT_TOLERANCE_MINUTES = 40;

    public static ShiftViewState of(
                        ShiftStatus status,
                        OffsetDateTime startTs,
                        OffsetDateTime endTs,
                        OffsetDateTime now
    ) {
        boolean ended = now.isAfter(endTs);
        return switch (status) {
            case CANCELLED   -> CANCELLED;
            case COMPLETED   -> COMPLETED;
            case UNCOVERED   -> UNCOVERED;
            case IN_PROGRESS -> now.isAfter(endTs.plusMinutes(EXIT_TOLERANCE_MINUTES))
                                    ? MISSING_EXIT : IN_PROGRESS;
            case UNPLANNED, PENDING -> ended ? UNCOVERED : UNASSIGNED;
            case PLANNED     -> ended ? UNCOVERED : now.isBefore(startTs) ? SCHEDULED : LATE;
        };
    }
}   
