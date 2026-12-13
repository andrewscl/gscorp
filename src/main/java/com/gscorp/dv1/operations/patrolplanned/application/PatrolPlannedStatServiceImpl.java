package com.gscorp.dv1.operations.patrolplanned.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

import com.gscorp.dv1.operations.dashboard.web.dto.OpsPatrolsDashboardResponse;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlannedRepository;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedStateRow;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;
import com.gscorp.dv1.users.application.UserScopeService;
import com.gscorp.dv1.users.application.dto.ProjectScope;

import lombok.RequiredArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor 
public class PatrolPlannedStatServiceImpl implements PatrolPlannedStatService {

    private final UserScopeService userScopeService;
    private final PatrolPlannedRepository patrolPlannedRepository;

    @Value("${patrols.tolerance-minutes:5}")
    private long toleranceMinutes;

    @Override
    @Transactional(readOnly = true)
    public List<PatrolPlannedCountDto> getPatrolCountsLast24Hours() {

        ProjectScope scope = userScopeService.getProjectScope();

        if (scope.hasNoAccess()) return List.of();

        OffsetDateTime now = OffsetDateTime.now();
        List<PatrolPlannedStateRow> rows = patrolPlannedRepository.findStateRows(
                scope.ignoreFilter(), scope.projectIds(), now.minusHours(24), now);

        return PatrolCountCalculator.classify(rows, now, Duration.ofMinutes(toleranceMinutes));
    }

    @Override
    @Transactional(readOnly = true)
    public OpsPatrolsDashboardResponse getPatrolsDashboardLast24Hours() {
        ProjectScope scope = userScopeService.getProjectScope();
        if (scope.hasNoAccess()) return new OpsPatrolsDashboardResponse(List.of(), List.of());
        OffsetDateTime now = OffsetDateTime.now();
        List<PatrolPlannedStateRow> rows = patrolPlannedRepository.findStateRows(
                scope.ignoreFilter(), scope.projectIds(), now.minusHours(24), now);
        Duration tol = Duration.ofMinutes(toleranceMinutes);

        return new OpsPatrolsDashboardResponse(
            PatrolCountCalculator.classify(rows, now, tol),
            PatrolCountCalculator.classifyBySite(rows, now, tol)
        );
    }

}
