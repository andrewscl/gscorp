package com.gscorp.dv1.operations.patrolexecution.application;

import java.util.UUID;

import org.springframework.web.multipart.MultipartFile;
import java.util.List;

import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.PhotoKind;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.FinishPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.MarkCheckpointRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.StartPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolExecutionViewDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolPanelDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PhotoDto;

public interface PatrolExecutionService {

    PatrolPanelDto getPatrolPanel(UUID userExternalId, Double lat, Double lon);

    PatrolExecutionViewDto start(UUID userExternalId, StartPatrolRequest request);

    PatrolExecutionViewDto current(UUID userExternalId);

    PatrolExecutionViewDto mark(
                            UUID userExternalId, UUID executionExternalId,
                            UUID checkpointExternalId, MarkCheckpointRequest request);

    PatrolExecutionViewDto finish(UUID userExternalId, UUID executionExternalId, FinishPatrolRequest request);

    int abortStale();

    PhotoDto addPhoto(SecurityUser su,
                        UUID executionId,
                        PhotoKind kind,
                        UUID checkpointId,
                        MultipartFile file);

    List<PhotoDto> listPhotos(SecurityUser su, UUID executionId);

    PhotoFile getPhotoFile(SecurityUser su, UUID executionId, UUID photoId);

}
