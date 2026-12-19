package com.gscorp.dv1.operations.patrolexecution.application;

import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.web.dto.in.FinishPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.MarkCheckpointRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.StartPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolExecutionViewDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolPanelDto;

public interface PatrolExecutionService {

    PatrolPanelDto getPatrolPanel(UUID userExternalId, Double lat, Double lon);

    PatrolExecutionViewDto start(UUID userExternalId, StartPatrolRequest request);

    PatrolExecutionViewDto current(UUID userExternalId);

    PatrolExecutionViewDto mark(
                            UUID userExternalId, UUID executionExternalId,
                            UUID checkpointExternalId, MarkCheckpointRequest request);

    PatrolExecutionViewDto finish(UUID userExternalId, UUID executionExternalId, FinishPatrolRequest request);

    int abortStale();

}
