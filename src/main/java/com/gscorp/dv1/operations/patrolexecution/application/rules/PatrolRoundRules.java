package com.gscorp.dv1.operations.patrolexecution.application.rules;

import com.gscorp.dv1.enums.PatrolExecutionStatus;
import com.gscorp.dv1.enums.RoundState;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecution;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

public final class PatrolRoundRules {

    private PatrolRoundRules() {}

    /** De varias ejecuciones de una misma ronda: completada > en curso > la última abortada. */
    public static Optional<PatrolExecution> pick(Collection<PatrolExecution> executions) {
        return executions.stream().min(Comparator.comparingInt((PatrolExecution e) -> rank(e.getStatus()))
                            .thenComparing(p -> p.getStartTime(), Comparator.reverseOrder()));
    }

    private static int rank(PatrolExecutionStatus status) {
        return switch (status) {
            case COMPLETED   -> 0;
            case IN_PROGRESS -> 1;
            default          -> 2;
        };
    }

    public static RoundState stateOf(OffsetDateTime startTs, boolean cancelled,
                                     PatrolExecutionStatus executionStatus,
                                     OffsetDateTime now, long earlyMinutes, long toleranceMinutes) {
        if (cancelled) return RoundState.CANCELLED;
        if (executionStatus == PatrolExecutionStatus.COMPLETED)   return RoundState.COMPLETED;
        if (executionStatus == PatrolExecutionStatus.IN_PROGRESS) return RoundState.IN_PROGRESS;
        // sin ejecución, o abortada: manda la hora
        if (now.isBefore(startTs.minusMinutes(earlyMinutes)))     return RoundState.SCHEDULED;
        if (now.isAfter(startTs.plusMinutes(toleranceMinutes)))   return RoundState.MISSED;
        return RoundState.IN_WINDOW;
    }
    
}
