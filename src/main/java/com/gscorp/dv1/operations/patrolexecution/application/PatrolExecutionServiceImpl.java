package com.gscorp.dv1.operations.patrolexecution.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;

import com.gscorp.dv1.components.ZoneResolver;
import com.gscorp.dv1.enums.PatrolExecutionStatus;
import com.gscorp.dv1.hr.employees.application.EmployeeService;
import com.gscorp.dv1.hr.employees.web.dto.EmployeeSelectDto;
import com.gscorp.dv1.operations.patrol.application.checkpoints.PatrolCheckpointService;
import com.gscorp.dv1.operations.patrol.application.schedules.PatrolScheduleService;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.PatrolRepository;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecution;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionRepository;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.projections.ContingencyRow;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.CheckpointRowDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.ContingencyRouteDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolExecutionViewDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolPanelDto;
import com.gscorp.dv1.operations.sites.application.SiteService;
import com.gscorp.dv1.operations.sites.web.dto.SiteDto;
import com.gscorp.dv1.shared.FileStorageService;
import com.gscorp.dv1.users.application.UserScopeService;
import com.gscorp.dv1.users.application.dto.ProjectScope;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatrolExecutionServiceImpl implements PatrolExecutionService{
    
    private final FileStorageService fileStorageService;
    private final EmployeeService employeeService;
    private final PatrolRepository patrolRepository;
    private final ZoneResolver zoneResolver;
    private final PatrolExecutionRepository patrolExecutionRepository;
    private final PatrolScheduleService patrolScheduleService;
    private final PatrolCheckpointService patrolCheckpointService;
    private final UserScopeService userScopeService;
    private final SiteService siteService;
    private final PlatformTransactionManager txManager;

    @Value("${file.patrol_files-dir}")              private String uploadFilesDir;
    @Value("${geofence.meters}")                    private double geofenceMeters;
    @Value("${patrols.tolerance-minutes}")          private long toleranceMinutes;
    @Value("${patrols.start-early-minutes}")        private long earlyMinutes;
    @Value("${patrols.max-duration-hours}")         private long maxHours;
    @Value("${patrols.checkpoint-distance-meters}") private double checkpointDistance;

    @Override
    @Transactional(readOnly = true)
    public PatrolPanelDto getPatrolPanel(UUID userExternalId, Double lat, Double lon) {
        EmployeeSelectDto employee = employeeService.findEmployeeByUserExternalId(userExternalId);
        PatrolExecutionViewDto current = getCurrent(employee.id())
                                            .map(this::view)
                                            .orElse(null);
        if (lat == null || lon == null) {
            return emptyPanel(current);
        }
        ProjectScope scope = userScopeService.getProjectScope();
        SiteDto nearestSite = siteService.findNearestSite(
                                                    scope.ignoreFilter(), scope.projectIds(), lat, lon);
        if (nearestSite == null) {
            return emptyPanel(current);
        }
        double siteLat = nearestSite.lat();
        double siteLon = nearestSite.lon();
        List<ContingencyRouteDto> contingencies = patrolRepository.findContingency(nearestSite.id())
                                                            .stream()
                                                            .map(ContingencyRouteDto::fromProjection)
                                                            .toList();
        return new PatrolPanelDto(nearestSite.name(), nearestSite.externalId(), siteLat, siteLon,
                                    geofenceMeters, OffsetDateTime.now(), current,
                                    List.of(), List.of(), List.of());
    }

    private PatrolPanelDto emptyPanel(PatrolExecutionViewDto current) {
        return new PatrolPanelDto(null, null, null, null,
                                    geofenceMeters, OffsetDateTime.now(), current,
                                    List.of(), List.of(), List.of());
    }

    private Optional<PatrolExecution> getCurrent(Long employeeId) {
        return patrolExecutionRepository
                    .findFullByEmployeeAndStatus(employeeId, PatrolExecutionStatus.IN_PROGRESS)
                    .stream()
                    .findFirst();
    }

    private PatrolExecutionViewDto view(PatrolExecution e) {
        var rows = e.getCheckpointExecutions().stream()
                        .map( c -> new CheckpointRowDto(
                            c.getExternalId(), 
                            c.getCheckpointOrder(),
                            c.getPatrolExecution().getPatrol().getName(),
                            c.getNotes(),
                            c.getRealLatitude(),
                            c.getRealLongitude(),
                            c.getExpectedArrival(),
                            c.getArrivalTime(),
                            c.getDistanceM(),
                            c.getLocationOk()))
                        .toList();
        int marked = (int) rows.stream().filter(r -> r.arrivalTime() != null ).count();
        return new PatrolExecutionViewDto(
                            e.getExternalId(),
                            e.getStatus().name(),
                            e.getPatrol().getName(),
                            e.getPatrol().getSite().getName(),
                            e.getStartTime(),
                            OffsetDateTime.now(),
                            geofenceMeters,
                            marked,
                            rows.size(),
                            rows);

    }



}










