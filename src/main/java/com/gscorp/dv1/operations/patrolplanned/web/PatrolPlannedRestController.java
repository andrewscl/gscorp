package com.gscorp.dv1.operations.patrolplanned.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import com.gscorp.dv1.operations.patrolplanned.application.PatrolPlannedService;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDetailDto;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/patrols-planned")
@RequiredArgsConstructor
public class PatrolPlannedRestController {

    private final PatrolPlannedService patrolPlannedService;

    @GetMapping("/{externalId}")
    public PatrolPlannedDetailDto detail(@PathVariable UUID externalId) {
        return patrolPlannedService.getDetail(externalId);
    }
    
}
