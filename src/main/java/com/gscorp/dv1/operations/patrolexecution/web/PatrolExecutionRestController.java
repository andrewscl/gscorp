package com.gscorp.dv1.operations.patrolexecution.web;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.operations.patrolexecution.application.PatrolExecutionService;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.StartPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolExecutionViewDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolPanelDto;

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

}
