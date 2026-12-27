package com.gscorp.dv1.operations.shifts.web;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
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

import com.gscorp.dv1.components.ZoneResolver;
import com.gscorp.dv1.components.dto.ZoneResolutionResult;
import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.enums.ShiftStatus;
import com.gscorp.dv1.operations.shifts.application.ShiftService;
import com.gscorp.dv1.operations.shifts.web.dto.ShiftDto;
import com.gscorp.dv1.operations.sites.application.SiteService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/private/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftService shiftService;
    private final SiteService siteService;
    private final ZoneResolver zoneResolver;

    @GetMapping("/list")
    public String getShiftsTableView(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fromTs,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime toTs,
        @RequestParam(required = false) UUID projectExternalId,
        @RequestParam(required = false) UUID siteExternalId,
        @RequestParam(required=false) UUID shiftRequestExternalId,
        @RequestParam(required = false) ShiftStatus status,
        @RequestParam(required=false) String zoneId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size, // 💡 Corregido: Debe ser >= 1
        Model model,
        @AuthenticationPrincipal SecurityUser securityUser
    ) {
        if(securityUser == null) return "redirect:/login";
        UUID userExternalId = securityUser.getUser().getExternalId();
        ZoneResolutionResult zoneResolution = zoneResolver.resolveZone(userExternalId, zoneId);
        ZoneId zone = zoneResolution.zoneId();
        Page<ShiftDto> shifts;
        LocalDate fromDate;
        LocalDate toDate;
        if (fromTs != null && toTs != null) {
            // llegada desde el dashboard: ventana exacta con hora
            shifts = shiftService.getShiftListByWindow(userExternalId, fromTs, toTs,
                    projectExternalId, siteExternalId, shiftRequestExternalId, status, page, size, zoneId);
            fromDate = fromTs.atZoneSameInstant(zone).toLocalDate();
            toDate = toTs.atZoneSameInstant(zone).toLocalDate();
        } else {
            // entrada normal (menú): por días, hoy por defecto
            fromDate = (from != null) ? from : LocalDate.now(zone);
            toDate = (to != null) ? to : LocalDate.now(zone);
            shifts = shiftService.getShiftList(userExternalId, fromDate, toDate,
                    projectExternalId, siteExternalId, shiftRequestExternalId, status, page, size, zoneId);
        }
        model.addAttribute("shiftsPage", shifts);
        model.addAttribute("shifts", shifts.getContent());
        model.addAttribute("count", shifts.getTotalElements());
        model.addAttribute("sites", siteService
                                                        .getAllSitesByUser(userExternalId));
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("shiftStatuses", ShiftStatus.values());
        model.addAttribute("siteExternalId", siteExternalId);
        model.addAttribute("projectExternalId", projectExternalId);
        model.addAttribute("status", status);
        return "private/operations/shifts/views/shifts-list";
    }


    @GetMapping("/search")
    public String getShiftsListSearch(
        Model model,
        @AuthenticationPrincipal SecurityUser securityUser,
        @RequestParam(required=false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required=false) UUID projectId,
        @RequestParam(required=false) UUID siteId,
        @RequestParam(required=false) UUID shiftRequestExternalId,
        @RequestParam(required=false) ShiftStatus status,
        @RequestParam(required=false) String zoneId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        if(securityUser == null) return "redirect:/login";
        UUID userExternalId = securityUser.getUser().getExternalId();
        LocalDate effectiveStartDate = (from != null) ? from : LocalDate.now();
        LocalDate effectiveEndDate = (to != null) ? to : LocalDate.now();

        Page<ShiftDto> shifts = shiftService.getShiftList(
                userExternalId, effectiveStartDate, effectiveEndDate, 
                    projectId, siteId, shiftRequestExternalId, status, page, size, zoneId);
        model.addAttribute("shiftsPage", shifts);
        model.addAttribute("shifts", shifts.getContent());
        model.addAttribute("count", shifts.getTotalElements());
        model.addAttribute("fromDate", effectiveStartDate);
        model.addAttribute("toDate", effectiveEndDate);
        return "private/operations/shifts/fragments/shifts-list-rows :: rows";
    }


    @GetMapping("/create")
    public String createShift(Model model) {
        return "private/shifts/views/create-shift-view";
    }

    @GetMapping("/view/{externalId}")
    public String showShift(@PathVariable UUID externalId, Model model) {
        model.addAttribute("shiftExternalId", externalId);
        return "private/operations/shifts/fragments/view-shift";
    }

    @GetMapping("/edit/{externalId}")
    public String editShift(@PathVariable UUID externalId, Model model) {
        return "private/shifts/views/edit-shift-view";
    }

    @GetMapping("/employee-upcoming")
    public String getUpcomingShiftsForEmployee(
        Model model,
        @AuthenticationPrincipal SecurityUser securityUser,
        @RequestParam(required=false) Integer shiftsToShow,
        @RequestParam(required=false) String zoneId
    ) {
        if(securityUser == null) return "redirect:/login";
        List<ShiftDto> shifts = shiftService.getUpcomingShiftsForEmployee(
            securityUser, shiftsToShow, zoneId
        );
        System.out.println("Upcoming shifts: " + shifts);
        model.addAttribute("shifts", shifts);
        return "private/operations/shifts/fragments/employee-shifts-list";
    }

}
