package com.gscorp.dv1.operations.patrolplanned.application;

import java.time.ZoneId;

import com.gscorp.dv1.operations.patrol.infrastructure.patrols.Patrol;

public interface PatrolPlannedService {
    
    void generatePlannedForNext30days(
            Patrol patrol,
            String username,
            ZoneId zone);

    void processActivePatrols();

}
