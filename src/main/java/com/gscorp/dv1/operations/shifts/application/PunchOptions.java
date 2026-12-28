package com.gscorp.dv1.operations.shifts.application;

import java.util.Optional;

import com.gscorp.dv1.operations.shifts.infrastructure.Shift;

public record PunchOptions (
    Optional<Shift> toClose, Optional<Shift> toStart
){
    /** "IN", "OUT" o null si no puede marcar. */
    public String action() {
        if (toStart.isPresent()) return "IN";
        if (toClose.isPresent()) return "OUT";
        return null;
    }
}
