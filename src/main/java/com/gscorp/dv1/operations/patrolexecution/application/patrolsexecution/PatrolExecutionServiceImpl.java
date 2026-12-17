package com.gscorp.dv1.operations.patrolexecution.application.patrolsexecution;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;

import com.gscorp.dv1.components.ZoneResolver;
import com.gscorp.dv1.hr.employees.application.EmployeeService;
import com.gscorp.dv1.operations.patrol.application.checkpoints.PatrolCheckpointService;
import com.gscorp.dv1.operations.patrol.application.schedules.PatrolScheduleService;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.PatrolRepository;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionRepository;
import com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.out.PatrolPanelDto;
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
        if (lat == null || lon == null) {
            return emptyPanel();
        }
        ProjectScope scope = userScopeService.getProjectScope();
        SiteDto nearestSite = siteService.findNearestSite(
                                                    scope.ignoreFilter(), scope.projectIds(), lat, lon);
        if (nearestSite == null) {
            return emptyPanel();
        }
        double siteLat = nearestSite.lat();
        double siteLon = nearestSite.lon();
        return new PatrolPanelDto(nearestSite.name(), nearestSite.externalId(), siteLat, siteLon,
                                    geofenceMeters, OffsetDateTime.now(), null,
                                    List.of(), List.of(), List.of());
    }

    private PatrolPanelDto emptyPanel() {
        return new PatrolPanelDto(null, null, null, null,
                                    geofenceMeters, OffsetDateTime.now(), null,
                                    List.of(), List.of(), List.of());
    }

}










