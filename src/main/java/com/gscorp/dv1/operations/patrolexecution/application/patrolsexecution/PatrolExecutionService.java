package com.gscorp.dv1.operations.patrolexecution.application.patrolsexecution;

import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.out.PatrolPanelDto;

public interface PatrolExecutionService {

    PatrolPanelDto getPatrolPanel(UUID userExternalId, Double lat, Double lon);

}
