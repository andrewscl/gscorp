package com.gscorp.dv1.operations.patrolplanned.application;

import java.time.ZoneId;

import org.springframework.data.domain.Page;

import java.time.OffsetDateTime;

import com.gscorp.dv1.operations.patrol.infrastructure.patrols.Patrol;
import com.gscorp.dv1.operations.patrolexecution.application.PhotoFile;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDetailDto;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDto;
import java.util.UUID;

public interface PatrolPlannedService {
    
    void generatePlannedForNext30days(
            Patrol patrol, String username, ZoneId zone);

    void resyncFuture(Patrol patrol, String username);

    void processActivePatrols();

    Page<PatrolPlannedDto> getPatrolsPlannedList(
                                        OffsetDateTime from,
                                        OffsetDateTime to,
                                        UUID siteExternalId,
                                        int page,
                                        int size
                                    );

    PatrolPlannedDto getPatrolPlannedByExternalId(UUID externalId);

    PatrolPlannedDetailDto getDetail(UUID externalId);

    PhotoFile getPhotoFileForReview(UUID plannedExternalId, UUID photoExternalId);

}
