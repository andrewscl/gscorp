package com.gscorp.dv1.operations.patrol.web.patrols;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.operations.patrol.application.patrols.PatrolService;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.CreatePatrolRequest;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.PatrolDto;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.UpdatePatrolRequest;
import com.gscorp.dv1.users.application.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/patrols")
@RequiredArgsConstructor
public class PatrolRestController {

    private final PatrolService patrolService;
    private final UserService userService;

    @PostMapping("/create")
    public ResponseEntity<PatrolDto> createPatrol(
        @Valid @RequestBody CreatePatrolRequest req,
        UriComponentsBuilder ucb,
        Authentication authentication
        ) {

        //Resolver usuario
        Long userId = userService.getUserIdFromAuthentication(authentication);
        if (userId == null) {
            throw new AuthenticationCredentialsNotFoundException("Usuario no autenticado");
        }
        PatrolDto saved = patrolService.savePatrol(req, userId);
        var location = ucb.path("/api/patrols/{externalId}")
                            .buildAndExpand(saved.externalId())
                            .toUri();
        return ResponseEntity.created(location).body(saved);
    }


    @PutMapping("/update/{externalId}")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'ANALIYST')")
    public ResponseEntity<PatrolDto> updatePatrol(
        @PathVariable UUID externalId,
        @Valid @RequestBody UpdatePatrolRequest req,
        @AuthenticationPrincipal SecurityUser securityUser
    ) {
        PatrolDto updated = patrolService.updatePatrol(
                                externalId, req, securityUser.getUsername());
        return ResponseEntity.ok(updated);
    }

}
