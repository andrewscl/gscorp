package com.gscorp.dv1.operations.patrolexecution.application;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.gscorp.dv1.components.ZoneResolver;
import com.gscorp.dv1.components.dto.ZoneResolutionResult;
import com.gscorp.dv1.config.security.SecurityUser;
import com.gscorp.dv1.enums.PatrolExecutionStatus;
import com.gscorp.dv1.enums.RoundState;
import com.gscorp.dv1.hr.employees.application.EmployeeService;
import com.gscorp.dv1.hr.employees.infrastructure.Employee;
import com.gscorp.dv1.hr.employees.web.dto.EmployeeSelectDto;
import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpoint;
import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpointRepository;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.Patrol;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.PatrolRepository;
import com.gscorp.dv1.operations.patrolexecution.application.rules.PatrolRoundRules;
import com.gscorp.dv1.operations.patrolexecution.application.rules.PatrolStartRules;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.PhotoKind;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution.CheckpointExecution;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecution;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionPhoto;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionPhotoRepository;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionRepository;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.FinishPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.MarkCheckpointRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.in.StartPatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.CheckpointRowDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.ContingencyRouteDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.HistoryItemDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolExecutionViewDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PatrolPanelDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PhotoDto;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlanned;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlannedRepository;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.AgendaRow;
import com.gscorp.dv1.operations.patrolplanned.web.dto.AgendaItemDto;
import com.gscorp.dv1.operations.sites.application.SiteService;
import com.gscorp.dv1.operations.sites.infrastructure.Site;
import com.gscorp.dv1.operations.sites.web.dto.SiteDto;
import com.gscorp.dv1.shared.PrivateImageStorage;
import com.gscorp.dv1.users.application.UserScopeService;
import com.gscorp.dv1.users.application.dto.ProjectScope;
import com.gscorp.dv1.utilities.GeoDistanceCalculator;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatrolExecutionServiceImpl implements PatrolExecutionService{

    private final EmployeeService employeeService;
    private final PatrolRepository patrolRepository;
    private final PatrolCheckpointRepository patrolCheckpointRepository;
    private final PatrolExecutionRepository patrolExecutionRepository;
    private final PatrolPlannedRepository patrolPlannedRepository;
    private final UserScopeService userScopeService;
    private final SiteService siteService;
    private final ZoneResolver zoneResolver;
    private final PlatformTransactionManager txManager;
    private final PatrolExecutionPhotoRepository patrolExecutionPhotoRepository;
    private final PrivateImageStorage privateImageStorage;

    @PersistenceContext
    private EntityManager em;

    @Value("${file.patrol_files-dir}")              private String uploadFilesDir;
    @Value("${geofence.meters}")                    private double geofenceMeters;
    @Value("${patrols.tolerance-minutes}")          private long toleranceMinutes;
    @Value("${patrols.start-early-minutes}")        private long earlyMinutes;
    @Value("${patrols.max-duration-hours}")         private long maxHours;
    @Value("${patrols.checkpoint-distance-meters}") private double checkpointDistance;
    @Value("${patrols.photos.max-per-checkpoint}") private int maxPerCheckpoint;
    @Value("${patrols.photos.max-per-round}") private int maxPerRound;

    private static final long AGENDA_HOURS_AHEAD = 12;

    @Override
    @Transactional(readOnly = true)
    public PatrolPanelDto getPatrolPanel(UUID userExternalId, Double lat, Double lon) {
        EmployeeSelectDto employee = getEmployee(userExternalId);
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
        OffsetDateTime now = OffsetDateTime.now();
        List<AgendaRow> agenda = patrolPlannedRepository.findAgenda(nearestSite.id(), 
                                                                    now.minusMinutes(toleranceMinutes),
                                                                    now.plusHours(AGENDA_HOURS_AHEAD));
        List<AgendaItemDto> agendaItems = buildAgenda(agenda, now, current != null);
        
        List<HistoryItemDto> history = patrolExecutionRepository
                                            .findHistory(nearestSite.id(), PageRequest.of(0, 10))
                                            .stream()
                                            .map(HistoryItemDto::fromProjection)
                                            .toList();
        return new PatrolPanelDto(nearestSite.name(), nearestSite.externalId(), siteLat, siteLon,
                                    geofenceMeters, now, current,
                                    agendaItems, contingencies, history);
    }

    @Override
    public PatrolExecutionViewDto start(UUID userExternalId, StartPatrolRequest req) {
        EmployeeSelectDto employee = getEmployee(userExternalId);
        TransactionTemplate tx = new TransactionTemplate(txManager);
        try {
            return tx.execute(status -> doStart(employee, userExternalId, req));
        } catch (DataIntegrityViolationException e) {
            throw conflict("Ya tienes una ronda en curso o esta ronda ya fue iniciada.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PatrolExecutionViewDto current(UUID userExternalId) {
        EmployeeSelectDto employee = getEmployee(userExternalId);
        return getCurrent(employee.id()).map(this::view).orElse(null);
    }

    @Override
    @Transactional
    public PatrolExecutionViewDto mark(UUID userExternalId, UUID executionExternalId,
                                    UUID checkpointExternalId, MarkCheckpointRequest req) {
        EmployeeSelectDto employee = getEmployee(userExternalId);
        PatrolExecution exec = loadOwned(executionExternalId, employee.id());
        if (exec.getStatus() != PatrolExecutionStatus.IN_PROGRESS) {
            throw conflict("La ronda ya no está en curso.");
        }
        CheckpointExecution requested = exec.getCheckpointExecutions().stream()
                .filter(c -> c.getExternalId().equals(checkpointExternalId))
                .findFirst()
                .orElseThrow(() -> notFound("Punto no encontrado."));
        if (requested.getArrivalTime() != null) {
            throw conflict("Este punto ya fue marcado.");
        }
        CheckpointExecution next = exec.getCheckpointExecutions().stream()
                .filter(c -> c.getArrivalTime() == null)
                .findFirst()
                .orElseThrow();                              // existe al menos "requested"
        if (requested != next) {
            throw conflict("Debes marcar primero: " + next.getCheckpointName());
        }
        if (req.accuracyM() > geofenceMeters) {
            throw conflict(String.format(
                "La precisión del GPS es insuficiente (±%.0f m). Espera unos segundos o acércate.",
                req.accuracyM()));
        }
        double distance = GeoDistanceCalculator.haversineMeters(
                req.latitude(), req.longitude(),
                requested.getPlannedLatitude().doubleValue(),
                requested.getPlannedLongitude().doubleValue());
        if (distance > geofenceMeters) {
            throw conflict(String.format(
                "Estás a %.0f m del punto. Debes estar a %.0f m o menos.", distance, geofenceMeters));
        }
        requested.setArrivalTime(OffsetDateTime.now());
        requested.setRealLatitude(BigDecimal.valueOf(req.latitude()));
        requested.setRealLongitude(BigDecimal.valueOf(req.longitude()));
        requested.setAccuracyM(req.accuracyM());
        requested.setDistanceM(distance);
        requested.setLocationOk(true);
        requested.setNotes(req.notes());
        return view(exec);
    }

    @Override
    @Transactional
    public PatrolExecutionViewDto finish(UUID userExternalId, UUID executionExternalId,
                                        FinishPatrolRequest req) {
        EmployeeSelectDto employee = getEmployee(userExternalId);
        PatrolExecution exec = loadOwned(executionExternalId, employee.id());

        if (exec.getStatus() != PatrolExecutionStatus.IN_PROGRESS) {
            throw conflict("La ronda ya fue cerrada.");
        }

        boolean allMarked = exec.getCheckpointExecutions().stream()
                .allMatch(c -> c.getArrivalTime() != null);

        if (allMarked) {
            exec.setStatus(PatrolExecutionStatus.COMPLETED);
        } else {
            String reason = (req == null || req.reason() == null) ? "" : req.reason().trim();
            if (reason.isEmpty()) {
                throw badRequest("Faltan puntos por marcar. Indica el motivo para cerrar la ronda.");
            }
            exec.setStatus(PatrolExecutionStatus.ABORTED);
            exec.setDescription(reason);
        }

        exec.setEndTime(OffsetDateTime.now());
        return view(exec);
    }


    @Override
    @Transactional
    public int abortStale() {
        OffsetDateTime now = OffsetDateTime.now();
        List<PatrolExecution> stale = patrolExecutionRepository
                .findByStatusAndStartTimeBefore(PatrolExecutionStatus.IN_PROGRESS, now.minusHours(maxHours));

        for (PatrolExecution e : stale) {
            e.setStatus(PatrolExecutionStatus.ABORTED);
            e.setEndTime(now);
            e.setDescription("Cierre automático: superó el tiempo máximo de " + maxHours + " horas.");
        }
        return stale.size();
    }


    @Transactional
    public PhotoDto addPhoto(SecurityUser su, UUID executionId, PhotoKind kind,
                            UUID checkpointId, MultipartFile file) {
        UUID userExternalId = su.getUser().getExternalId();
        EmployeeSelectDto employee = employeeService.findEmployeeByUserExternalId(userExternalId);
        PatrolExecution exec = loadOwned(executionId, employee.id());

        if (exec.getStatus() != PatrolExecutionStatus.IN_PROGRESS)
            throw conflict("La ronda ya fue cerrada.");

        CheckpointExecution cp = null;
        if (kind == PhotoKind.CHECKPOINT) {
            if (checkpointId == null) throw badRequest("Indica el punto de control.");
            cp = exec.getCheckpointExecutions().stream()
                    .filter(c -> c.getExternalId().equals(checkpointId))
                    .findFirst()
                    .orElseThrow(() -> notFound("Punto de control no encontrado."));
            if (patrolExecutionPhotoRepository.countByCheckpointExecutionId(cp.getId()) >= maxPerCheckpoint)
                throw conflict("Ya alcanzaste el máximo de fotos para este punto.");
        } else if (checkpointId != null) {
            throw badRequest("Esta foto no debe indicar un punto de control.");
        }

        if (patrolExecutionPhotoRepository.countByPatrolExecutionId(exec.getId()) >= maxPerRound)
            throw conflict("Ya alcanzaste el máximo de fotos de la ronda.");

        var stored = privateImageStorage.store(file, "executions/" + exec.getExternalId());
        try {
            PatrolExecutionPhoto photo = patrolExecutionPhotoRepository.saveAndFlush(PatrolExecutionPhoto.builder()
                    .patrolExecution(exec)
                    .checkpointExecution(cp)
                    .kind(kind)
                    .storageKey(stored.key())
                    .contentType(stored.contentType())
                    .sizeBytes(stored.size())
                    .takenAt(OffsetDateTime.now())
                    .build());
            return new PhotoDto(photo.getExternalId(), kind.name(), checkpointId, photo.getTakenAt());
        } catch (RuntimeException e) {
            privateImageStorage.delete(stored.key());          // no dejar archivos huérfanos
            throw e;
        }
    }


    @Override
    @Transactional(readOnly = true)
    public List<PhotoDto> listPhotos(SecurityUser su, UUID executionId) {
        UUID userExternalId = su.getUser().getExternalId();
        EmployeeSelectDto employee = employeeService.findEmployeeByUserExternalId(userExternalId);
        PatrolExecution exec = loadOwned(executionId, employee.id());
        return patrolExecutionPhotoRepository.findByPatrolExecutionIdOrderByTakenAtAsc(exec.getId()).stream()
                .map(p -> new PhotoDto(
                        p.getExternalId(),
                        p.getKind().name(),
                        p.getCheckpointExecution() != null ? p.getCheckpointExecution().getExternalId() : null,
                        p.getTakenAt()))
                .toList();
    }


    @Override
    @Transactional(readOnly = true)
    public PhotoFile getPhotoFile(SecurityUser su, UUID executionId, UUID photoId) {
        UUID userExternalId = su.getUser().getExternalId();
        EmployeeSelectDto employee = employeeService.findEmployeeByUserExternalId(userExternalId);
        PatrolExecution exec = loadOwned(executionId, employee.id());
        PatrolExecutionPhoto photo = patrolExecutionPhotoRepository
                .findByExternalIdAndPatrolExecutionId(photoId, exec.getId())
                .orElseThrow(() -> notFound("Foto no encontrada."));
        Path path = privateImageStorage.resolve(photo.getStorageKey());
        if (!Files.isRegularFile(path)) throw notFound("Archivo no disponible.");
        return new PhotoFile(path, photo.getContentType());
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
                            c.getCheckpointName(),
                            c.getNotes(),
                            c.getPlannedLatitude(),
                            c.getPlannedLongitude(),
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

    private List<AgendaItemDto> buildAgenda(List<AgendaRow> rows, OffsetDateTime now, boolean hasCurrent) {
        if (rows.isEmpty()) return List.of();

        Map<Long, List<PatrolExecution>> executionsByPlanned = patrolExecutionRepository
                .findByPlannedIds(rows.stream().map(a -> a.getId()).toList())
                .stream()
                .collect(Collectors.groupingBy(e -> e.getPatrolPlanned().getId()));

        return rows.stream().map(row -> {
            PatrolExecutionStatus execStatus = PatrolRoundRules
                    .pick(executionsByPlanned.getOrDefault(row.getId(), List.of()))
                    .map(a -> a.getStatus())
                    .orElse(null);
            RoundState state = PatrolRoundRules.stateOf(row.getStartTs(), row.getCancelledAt() != null,
                    execStatus, now, earlyMinutes, toleranceMinutes);
            boolean canStart = state == RoundState.IN_WINDOW && !hasCurrent;
            return new AgendaItemDto(row.getPatrolPlannedExternalId(), row.getPatrolName(),
                    row.getStartTs(), state.name(), state.getDisplayName(), canStart);
        }).toList();
    }


    private PatrolExecutionViewDto doStart(EmployeeSelectDto employee, UUID userExternalId,
                                       StartPatrolRequest req) {
    if (getCurrent(employee.id()).isPresent()) {
        throw conflict("Ya tienes una ronda en curso.");
    }
    boolean planned = req.patrolPlannedExternalId() != null;
    boolean free = req.patrolExternalId() != null;
    if (planned == free) {
        throw badRequest("Indica una ronda programada o una ruta de contingencia.");
    }
    PatrolPlanned patrolPlanned = null;
    Patrol patrol;
    if (planned) {
        patrolPlanned = patrolPlannedRepository
                .findByExternalIdWithPatrolAndSite(req.patrolPlannedExternalId())
                .orElseThrow(() -> notFound("Ronda programada no encontrada."));
        patrol = patrolPlanned.getPatrol();
        if (patrolPlanned.getCancelledAt() != null) {
            throw conflict("Esta ronda fue cancelada.");
        }
        if (!Boolean.TRUE.equals(patrol.getActive())) {
            throw conflict("Esta ronda ya no está activa.");
        }
        if (!PatrolStartRules.canStart(patrolPlanned.getStartTs(), OffsetDateTime.now(),
                                       earlyMinutes, toleranceMinutes)) {
            throw conflict("Esta ronda no está habilitada para iniciarse en este momento.");
        }
        if (patrolExecutionRepository.existsByPatrolPlannedIdAndStatusIn(
                patrolPlanned.getId(),
                List.of(PatrolExecutionStatus.IN_PROGRESS, PatrolExecutionStatus.COMPLETED))) {
            throw conflict("Esta ronda ya fue iniciada o realizada.");
        }
    } else {
        patrol = patrolRepository.findByExternalId(req.patrolExternalId())
                .orElseThrow(() -> notFound("Ruta no encontrada."));
        // rama programada
        if (!Boolean.TRUE.equals(patrol.getActive())) {
            throw conflict("Esta ronda ya no está activa.");
        }
        // rama contingencia (línea 335)
        if (!Boolean.TRUE.equals(patrol.getActive())
                || !Boolean.TRUE.equals(patrol.getContingency())) {
            throw conflict("Esta ruta no está disponible como contingencia.");
        }
    }
    Site site = patrol.getSite();
    assertSiteInScope(site);
    double distance = GeoDistanceCalculator.haversineMeters(req.latitude(), req.longitude(),
            site.getLat().doubleValue(), site.getLon().doubleValue());   // ver: tipo de lat/lon
    if (distance > geofenceMeters) {
        throw conflict(String.format("Estás a %.0f m de la instalación. Debes estar a %.0f m o menos.",
                distance, geofenceMeters));
    }
    List<PatrolCheckpoint> cps = patrolCheckpointRepository.findActiveOrdered(patrol.getId());
    if (cps.isEmpty()) {
        throw conflict("Esta ronda no tiene puntos de control activos.");
    }
    ZoneResolutionResult zr = zoneResolver.resolveZone(userExternalId, req.clientTimezone());
    PatrolExecution exec = PatrolExecution.builder()
            .patrol(patrol)
            .patrolPlanned(patrolPlanned)                             // null en rondas libres
            .employee(em.getReference(Employee.class, employee.id()))
            .clientStartTime(req.clientTs())
            .latitude(BigDecimal.valueOf(req.latitude()))
            .longitude(BigDecimal.valueOf(req.longitude()))
            .clientTimezone(zr.zoneId().getId())
            .timezoneSource(zr.source())
            .status(PatrolExecutionStatus.IN_PROGRESS)
            .build();
    int order = 1;
    for (PatrolCheckpoint cp : cps) {
        if (cp.getLatitude() == null || cp.getLongitude() == null) {
            throw conflict("El punto «" + cp.getName() + "» no tiene coordenadas.");
        }
        exec.addCheckpointExecution(CheckpointExecution.builder()
                .checkpoint(cp)
                .checkpointOrder(order++)
                .checkpointName(cp.getName())
                .plannedLatitude(cp.getLatitude())
                .plannedLongitude(cp.getLongitude())
                .build());
    }

    patrolExecutionRepository.saveAndFlush(exec);
    return view(exec);
}


    private void assertSiteInScope(Site site) {
        ProjectScope scope = userScopeService.getProjectScope();
        if (scope.ignoreFilter()) return;
        if (!scope.projectIds().contains(site.getProject().getId()))
            throw notFound("Sitio no encontrado.");
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private EmployeeSelectDto getEmployee(UUID userExternalId) {
        EmployeeSelectDto employee = employeeService.findEmployeeByUserExternalId(userExternalId);
        if (employee == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu usuario no tiene una ficha de empleado asociada.");
        }
        return employee;
    }

    private PatrolExecution loadOwned(UUID externalId, Long employeeId) {
        PatrolExecution exec = patrolExecutionRepository.findFullByExternalId(externalId)
                .orElseThrow(() -> notFound("Ronda no encontrada."));
        if (!exec.getEmployee().getId().equals(employeeId)) {
            throw notFound("Ronda no encontrada.");
        }
        return exec;
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

}










