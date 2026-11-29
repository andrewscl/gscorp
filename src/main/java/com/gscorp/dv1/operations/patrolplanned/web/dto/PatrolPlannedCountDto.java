package com.gscorp.dv1.operations.patrolplanned.web.dto;

import java.time.OffsetDateTime;

public record PatrolPlannedCountDto(
    OffsetDateTime startTs,
    int dueRounds,
    int completedRounds,
    int inProgressRounds,
    int missedRounds
) {
    public static PatrolPlannedCountDto of(
        OffsetDateTime startTs,
        int completed,
        int inProgress,
        int missed
    ) {
        return new PatrolPlannedCountDto(
            startTs,
            completed + inProgress + missed,
            completed,
            inProgress,
            missed
        );
    }
}
