package com.gscorp.dv1.operations.patrolexecution.application.rules;

import java.time.OffsetDateTime;

public final class PatrolStartRules {

    private PatrolStartRules() {}

    /** Se puede iniciar desde (inicio - early) hasta (inicio + tolerancia). */
    public static boolean canStart(OffsetDateTime plannedStart, OffsetDateTime now,
                                   long earlyMinutes, long lateMinutes) {
        return !now.isBefore(plannedStart.minusMinutes(earlyMinutes))
            && !now.isAfter(plannedStart.plusMinutes(lateMinutes));
    }

}
