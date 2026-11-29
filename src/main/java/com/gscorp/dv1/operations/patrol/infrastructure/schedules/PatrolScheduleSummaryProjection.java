package com.gscorp.dv1.operations.patrol.infrastructure.schedules;

public interface PatrolScheduleSummaryProjection {
    Long getTotalPatrolSchedules();
    Long getScheduledPatrolSchedules();
    Long getInProgressPatrolSchedules();
    Long getCompletedPatrolSchedules();
    Long getMissedPatrolSchedules();
}
