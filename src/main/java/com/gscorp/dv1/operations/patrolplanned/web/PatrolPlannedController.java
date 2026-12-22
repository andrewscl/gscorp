package com.gscorp.dv1.operations.patrolplanned.web;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.data.domain.Page;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.operations.patrolplanned.application.PatrolPlannedService;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDto;
import com.gscorp.dv1.operations.sites.application.SiteService;

@Controller
@RequestMapping("/private/patrols-planned")
@RequiredArgsConstructor
public class PatrolPlannedController {

    private final PatrolPlannedService patrolPlannedService;
    private final SiteService siteService;

    private static final ZoneId ZONE = ZoneId.of("America/Santiago");

    @GetMapping("/list")
    public String getPatrolsTableView(
                    Model model,
                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size
    ) {
        model.addAttribute("fromDate", from);
        model.addAttribute("toDate", to);
        model.addAttribute("sites", siteService.findByUserScope());
        return "private/operations/patrols-planned/patrols-planned-list";
    }

@GetMapping("/search")
public String search(Model model,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) UUID siteExternalId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {

    OffsetDateTime start;
    OffsetDateTime endExclusive;

    if (from == null && to == null) {                       // sin filtros: ventana del dashboard
        endExclusive = OffsetDateTime.now(ZONE);
        start = endExclusive.minusHours(24);
    } else {                                                // con fechas: días calendario
        LocalDate first = (from != null) ? from : to;       // solo "hasta" => ese día
        LocalDate last  = (to   != null) ? to   : LocalDate.now(ZONE);   // solo "desde" => hasta hoy
        if (last.isBefore(first)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rango de fechas es inválido");
        }
        start = first.atStartOfDay(ZONE).toOffsetDateTime();
        endExclusive = last.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();
    }

    Page<PatrolPlannedDto> result = patrolPlannedService.getPatrolsPlannedList(
            start, endExclusive, siteExternalId, 
            Math.max(page, 0), Math.min(Math.max(size, 1), 100));

    model.addAttribute("patrolsPlanned", result);
    return "private/operations/patrols-planned/fragments/patrols-planned-table-rows :: rows";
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
