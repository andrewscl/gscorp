package com.gscorp.dv1.operations.patrolexecution.application;

import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolPanelDto;

public interface PatrolExecutionService {

    PatrolPanelDto getPatrolPanel(UUID userExternalId, Double lat, Double lon);

}
