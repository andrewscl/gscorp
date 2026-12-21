package com.gscorp.dv1.operations.patrolplanned.web;

import lombok.RequiredArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.data.domain.Page;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.operations.patrolplanned.application.PatrolPlannedService;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDto;

@Controller
@RequestMapping("/private/patrols-planned")
@RequiredArgsConstructor
public class PatrolPlannedController {

    private final PatrolPlannedService patrolPlannedService;
    
    @GetMapping("/list")
    public String getPatrolsTableView(
                Model model,
                    @AuthenticationPrincipal SecurityUser securityUser,
                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size
                ) {

        OffsetDateTime end = (to != null) ? to : OffsetDateTime.now();
        OffsetDateTime start = (from != null) ? from : end.minusHours(24);

        Page<PatrolPlannedDto> patrols = patrolPlannedService.getPatrolsPlannedList(
                                                                    start, end, page, size);
        if(patrols == null || patrols.isEmpty()) {
            model.addAttribute("infoMessage", 
            "No se encontraron rondas de supervisión asociadas a su usuario.");
        } else {
            model.addAttribute("patrolsPlanned", patrols);
        }
        System.out.println("Patrols retrieved: " + (patrols != null ? patrols.getTotalElements() : 0));
        return "private/operations/patrols-planned/patrols-planned-list";
    }


    @GetMapping("/view/{externalId}")
    public String getPatrolPlannedView(
                    @PathVariable("externalId") UUID externalId,
                    Model model,
                    @AuthenticationPrincipal SecurityUser securityUser
    ){
        PatrolPlannedDto patrolPlanned = patrolPlannedService.getPatrolPlannedByExternalId(externalId);
        model.addAttribute("patrolPlanned", patrolPlanned);
        return "private/operations/patrols-planned/view-patrol-planned";
    }

}
