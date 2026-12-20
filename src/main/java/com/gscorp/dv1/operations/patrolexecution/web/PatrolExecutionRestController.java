package com.gscorp.dv1.operations.patrolexecution.web;

import java.util.List;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.operations.patrolexecution.application.PatrolExecutionService;
import com.gscorp.dv1.operations.patrolexecution.application.PhotoFile;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.PhotoKind;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.FinishPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.MarkCheckpointRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.StartPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolExecutionViewDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolPanelDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PhotoDto;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/patrol-executions")
@RequiredArgsConstructor
public class PatrolExecutionRestController {

    private final PatrolExecutionService patrolExecutionService;

    @GetMapping("/panel")
    public PatrolPanelDto panel(
                            @AuthenticationPrincipal SecurityUser securityUser,
                            @RequestParam(required = false) Double lat,
                            @RequestParam(required = false) Double lon) {
        return patrolExecutionService.getPatrolPanel(securityUser.getUser().getExternalId(), lat, lon);
    }

    @PostMapping("/start")
    public PatrolExecutionViewDto start(
            @AuthenticationPrincipal SecurityUser securityUser,
            @Valid @RequestBody StartPatrolRequest request) {
        return patrolExecutionService.start(securityUser.getUser().getExternalId(), request);
    }

    @GetMapping("/current")
    public ResponseEntity<PatrolExecutionViewDto> current(
            @AuthenticationPrincipal SecurityUser securityUser) {
        PatrolExecutionViewDto dto =
                patrolExecutionService.current(securityUser.getUser().getExternalId());
        return dto == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(dto);
    }

    @PostMapping("/{executionId}/checkpoints/{checkpointId}/mark")
    public PatrolExecutionViewDto mark(
            @AuthenticationPrincipal SecurityUser securityUser,
            @PathVariable UUID executionId,
            @PathVariable UUID checkpointId,
            @Valid @RequestBody MarkCheckpointRequest request) {
        return patrolExecutionService.mark(
                securityUser.getUser().getExternalId(), executionId, checkpointId, request);
    }


    @PostMapping("/{executionId}/finish")
    public PatrolExecutionViewDto finish(
            @AuthenticationPrincipal SecurityUser securityUser,
            @PathVariable UUID executionId,
            @Valid @RequestBody(required = false) FinishPatrolRequest request) {
        return patrolExecutionService.finish(
                securityUser.getUser().getExternalId(), executionId, request);
    }

    @PostMapping(value = "/{executionId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoDto> addPhoto(
            @AuthenticationPrincipal SecurityUser securityUser,
            @PathVariable UUID executionId,
            @RequestParam PhotoKind kind,
            @RequestParam(required = false) UUID checkpointId,
            @RequestParam("photo") MultipartFile photo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patrolExecutionService.addPhoto(securityUser, executionId, kind, checkpointId, photo));
    }


    @GetMapping("/{executionId}/photos")
    public List<PhotoDto> listPhotos(@AuthenticationPrincipal SecurityUser su,
                                    @PathVariable UUID executionId) {
        return patrolExecutionService.listPhotos(su, executionId);
    }

    @GetMapping("/{executionId}/photos/{photoId}")
    public ResponseEntity<Resource> getPhoto(@AuthenticationPrincipal SecurityUser su,
                                            @PathVariable UUID executionId,
                                            @PathVariable UUID photoId) {
        PhotoFile f = patrolExecutionService.getPhotoFile(su, executionId, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(f.path()));
    }


}
