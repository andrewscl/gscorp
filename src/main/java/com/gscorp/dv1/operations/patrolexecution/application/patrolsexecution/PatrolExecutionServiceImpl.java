package com.gscorp.dv1.operations.patrolexecution.application.patrolsexecution;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;

import com.gscorp.dv1.components.ZoneResolver;
import com.gscorp.dv1.hr.employees.application.EmployeeService;
import com.gscorp.dv1.operations.patrol.application.checkpoints.PatrolCheckpointService;
import com.gscorp.dv1.operations.patrol.application.schedules.PatrolScheduleService;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.PatrolRepository;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionRepository;
import com.gscorp.dv1.operations.sites.application.SiteService;
import com.gscorp.dv1.shared.FileStorageService;
import com.gscorp.dv1.users.application.UserScopeService;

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

}










