package com.gscorp.dv1.operations.dashboard.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.gscorp.dv1.attendance.application.AttendanceStatService;
import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.operations.dashboard.web.dto.OperationsDashboardResponse;
import com.gscorp.dv1.operations.dashboard.web.dto.OpsOverviewDashboardResponse;
import com.gscorp.dv1.operations.dashboard.web.dto.OpsPatrolsDashboardResponse;
import com.gscorp.dv1.operations.dashboard.web.dto.OpsPlanDashboardResponse;
import com.gscorp.dv1.operations.patrolplanned.application.PatrolPlannedStatService;
import com.gscorp.dv1.operations.shiftrequests.application.ShiftRequestStatService;
import com.gscorp.dv1.operations.shifts.application.ShiftStatService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/operations")
@RequiredArgsConstructor
public class OperationsRestController {

    private final ShiftRequestStatService shiftRequestStatService;
    private final AttendanceStatService attendanceStatService;
    private final ShiftStatService shiftStatService;
    private final PatrolPlannedStatService patrolPlannedStatService;

    @GetMapping("/ops-dashboard-metrics")
    public OpsOverviewDashboardResponse getOperationsDashboard (
                    @AuthenticationPrincipal SecurityUser securityUser
    ){
        if (securityUser == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado.");
        UUID userExternalId = securityUser.getUser().getExternalId();
        return new OpsOverviewDashboardResponse(
                shiftStatService.getShiftsCountLast24Hours(userExternalId),
                shiftStatService.getShiftsCountNext24Hours(userExternalId),
                patrolPlannedStatService.getPatrolCountsLast24Hours()
            );
    }

    @GetMapping("/ops-coverage-dashboard-metrics")
    public OperationsDashboardResponse getOperationsCoverageDashboard (
                    @AuthenticationPrincipal SecurityUser securityUser,
                    @RequestParam(required = false) String zoneIdStr
    ){
        if (securityUser == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado.");
        UUID userExternalId = securityUser.getUser().getExternalId();
        OperationsDashboardResponse metrics = new OperationsDashboardResponse(
                shiftRequestStatService
                    .getProjectSiteShiftRequestsSummaryTodaySummaryByUserExternalId(userExternalId),
                attendanceStatService
                    .getProjectSiteAttendancesTodaySummaryByUserExternalId(userExternalId),
                shiftStatService
                    .getLast24hoursProjectSiteShiftsSummary(userExternalId, zoneIdStr),
                shiftStatService.getShiftsCountLast24Hours(userExternalId)
            );
        return metrics;
    }

    @GetMapping("/ops-plan-dashboard-metrics")
    public OpsPlanDashboardResponse getOpsPlanDashboard (
                    @AuthenticationPrincipal SecurityUser securityUser,
                    @RequestParam(required = false) String zoneIdStr
    ){
        if (securityUser == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado.");
        UUID userExternalId = securityUser.getUser().getExternalId();
        return new OpsPlanDashboardResponse(
                shiftStatService.getNext24hoursProjectSiteShiftsSummary(userExternalId, zoneIdStr),
                shiftStatService.getShiftsCountNext24Hours(userExternalId)
        );
    }

    @GetMapping("/ops-patrols-dashboard-metrics")
    public OpsPatrolsDashboardResponse getOpsPatrolsDashboard (
                    @AuthenticationPrincipal SecurityUser securityUser
    ){
        if (securityUser == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado.");
        return new OpsPatrolsDashboardResponse(
                patrolPlannedStatService.getPatrolCountsLast24Hours()
        );
    }

}
