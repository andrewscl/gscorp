package com.gscorp.dv1.operations.patrol.application.patrols;

import java.util.List;
import java.util.UUID;

import com.gscorp.dv1.operations.patrol.web.patrols.dto.CreatePatrolRequest;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.PatrolDto;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.UpdatePatrolRequest;

public interface PatrolService {

    List<PatrolDto> getPatrolsByUserExternalUserId(UUID userExternalId);

    List<PatrolDto> getInScopePatrols();

    PatrolDto savePatrol (
                    CreatePatrolRequest request,
                    Long userId
    );

    PatrolDto getPatrolByExternalId(UUID externalId);

    PatrolDto updatePatrol (
                    UUID externalId,
                    UpdatePatrolRequest request,
                    String username
    );

    

}
