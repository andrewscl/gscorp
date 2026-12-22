package com.gscorp.dv1.operations.patrolplanned.application;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;      
import com.gscorp.dv1.components.SiteZoneResolver;
import com.gscorp.dv1.enums.RoundState;
import com.gscorp.dv1.hr.employees.infrastructure.Employee;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.PatrolRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpointRepository;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.Patrol;
import com.gscorp.dv1.operations.patrol.infrastructure.schedules.PatrolSchedule;
import com.gscorp.dv1.operations.patrol.infrastructure.schedules.PatrolScheduleRepository;
import com.gscorp.dv1.operations.patrolexecution.application.PhotoFile;
import com.gscorp.dv1.operations.patrolexecution.application.rules.PatrolRoundRules;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution.CheckpointExecution;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution.CheckpointExecutionRepository;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecution;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionPhoto;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionPhotoRepository;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecutionRepository;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PlannedCheckpointDto;
import com.gscorp.dv1.operations.patrolexecution.web.dto.out.PlannedPhotoDto;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlanned;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlannedRepository;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedProjection;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDetailDto;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDto;
import com.gscorp.dv1.shared.PrivateImageStorage;
import com.gscorp.dv1.users.application.UserScopeService;
import com.gscorp.dv1.users.application.dto.ProjectScope;

import jakarta.persistence.EntityNotFoundException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j 
@Service
@RequiredArgsConstructor
public class PatrolPlannedServiceImpl implements PatrolPlannedService {

    @Value("${patrols.start-early-minutes}") private long startEarlyMinutes;
    @Value("${patrols.tolerance-minutes}")   private long toleranceMinutes;
    @Qualifier("patrolImageStorage") private final PrivateImageStorage patrolImageStorage;

    private static final UUID NO_SITE = new UUID(0L, 0L);
    private static final String SYSTEM_USER = "SYSTEM_PROCESS";

    private final PatrolExecutionPhotoRepository photoRepository;
    private final PatrolScheduleRepository patrolScheduleRepository;
    private final PatrolPlannedRepository patrolPlannedRepository;
    private final PatrolRepository patrolRepository;
    private final PlatformTransactionManager txManager;
    private final SiteZoneResolver siteZoneResolver;
    private final UserScopeService userScopeService;
    private final PatrolCheckpointRepository patrolCheckpointRepository;
    private final PatrolExecutionRepository patrolExecutionRepository;
    private final CheckpointExecutionRepository checkpointExecutionRepository;

    @Override 
    @Transactional
    public void generatePlannedForNext30days(Patrol patrol, String username, ZoneId zone) {
        if (!Boolean.TRUE.equals(patrol.getActive())) return;
        LocalDate start = LocalDate.now(zone);
        LocalDate end = start.plusDays(30);
        List<PatrolSchedule> schedules =
            patrolScheduleRepository.findByPatrolExternalIdAndActiveTrue(patrol.getExternalId());
        if (schedules.isEmpty()) return;
        // lo que ya existe en el rango, para no duplicar
        Set<String> existing = patrolPlannedRepository
            .findKeys(patrol.getId(),
                    start.atStartOfDay(zone).toOffsetDateTime(),
                    end.plusDays(1).atStartOfDay(zone).toOffsetDateTime())
            .stream()
            .map(k -> k.getScheduleId() + "|" + k.getStartTs().toInstant())
            .collect(Collectors.toCollection(HashSet::new));
        List<PatrolPlanned> toSave = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            if (!runsOn(patrol, date)) continue;
            for (PatrolSchedule s : schedules) {
                OffsetDateTime startTs = date.atTime(s.getStartTime()).atZone(zone).toOffsetDateTime();
                if (!existing.add(s.getId() + "|" + startTs.toInstant())) continue;  // ya existía
                toSave.add(PatrolPlanned.builder()
                    .patrol(patrol).patrolSchedule(s)
                    .plannedDate(date).startTs(startTs)
                    .createdBy(username)
                    .build());
            }
        }
        if (!toSave.isEmpty()) patrolPlannedRepository.saveAll(toSave);
    }

    private boolean runsOn(Patrol p, LocalDate date) {
        int day = date.getDayOfWeek().getValue();     // 1 = lunes … 7 = domingo
        int a = p.getDayFrom(), b = p.getDayTo();
        return a <= b ? (day >= a && day <= b) : (day >= a || day <= b);  // rango que cruza el fin de semana
    }

    @Override
    @Transactional 
    public void resyncFuture(Patrol patrol, String username) {
        ZoneId zone = siteZoneResolver.zoneOf(patrol.getSite());
        patrolPlannedRepository.deleteFutureWithoutExecutions(patrol.getId(), OffsetDateTime.now());
        generatePlannedForNext30days(patrol, username, zone);
    }

    @Override
    public void processActivePatrols() {

        TransactionTemplate tx = new TransactionTemplate(txManager);
        int ok = 0, failed = 0;

        for (Patrol patrol : patrolRepository.findAllByActive(true)) {
            try {
                tx.executeWithoutResult(s -> generatePlannedForNext30days(patrol, SYSTEM_USER, siteZoneResolver.zoneOf(patrol.getSite())));
                ok++;
            } catch (Exception e) {
                failed++;
                log.error("Error generando rondas planificadas de {}", patrol.getExternalId(), e);
            }
        }
        log.info("Proyección de rondas: {} correctas, {} con error.", ok, failed);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PatrolPlannedDto> getPatrolsPlannedList(
                                OffsetDateTime from,
                                OffsetDateTime to,
                                UUID siteExternalId,
                                int page,
                                int size
    ) {
        ProjectScope scope = userScopeService.getProjectScope();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(5,size),200);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        boolean ignoreSite = (siteExternalId == null);
        UUID siteParam = ignoreSite ? NO_SITE : siteExternalId;
        Page<PatrolPlannedProjection> projections = patrolPlannedRepository
                                        .findPageByProjectIds(
                                        scope.ignoreFilter(),
                                        scope.projectIds(),
                                        from,
                                        to,
                                        ignoreSite,
                                        siteParam,
                                        pageable);

        List<Long> plannedIds = projections.getContent()
                .stream()
                .map(pp -> pp.getId()).toList();

        Map<Long, PatrolExecution> picked = new HashMap<>();
        Map<Long, long[]> counts = new HashMap<>();    // executionId -> {total, marcados}

        if (!plannedIds.isEmpty()) {
            patrolExecutionRepository.findByPlannedIds(plannedIds).stream()
                    .collect(Collectors.groupingBy(e -> e.getPatrolPlanned().getId()))
                    .forEach((plannedId, list) ->
                            PatrolRoundRules.pick(list).ifPresent(e -> picked.put(plannedId, e)));

            List<Long> executionIds = picked.values().stream().map(pe -> pe.getId()).toList();
            if (!executionIds.isEmpty()) {
                checkpointExecutionRepository.countByExecutionIds(executionIds)
                        .forEach(c -> counts.put(c.getExecutionId(),
                                new long[] { c.getTotal(), c.getMarked() }));
            }
        }

        OffsetDateTime now = OffsetDateTime.now();

        return projections.map(pp -> {
            PatrolExecution exec = picked.get(pp.getId());
            RoundState state = PatrolRoundRules.stateOf(
                    pp.getStartTs(), pp.getCancelledAt() != null,
                    exec == null ? null : exec.getStatus(),
                    now, startEarlyMinutes, toleranceMinutes);
            long[] c = (exec == null) ? null : counts.get(exec.getId());
            return PatrolPlannedDto.fromProjection(pp, state,
                    exec == null ? null : fullName(exec.getEmployee()),
                    c == null ? null : (int) c[1],
                    c == null ? null : (int) c[0]);
        });

    }


    @Override
    @Transactional(readOnly = true)
    public PatrolPlannedDto getPatrolPlannedByExternalId(UUID externalId) {
        ProjectScope scope = userScopeService.getProjectScope();
        return patrolPlannedRepository.findProjectionByExternalId(externalId,
                                                                    scope.ignoreFilter(),
                                                                    scope.projectIds())
                        .map(p -> PatrolPlannedDto.fromProjection(p, null, null, null, null))
                        .orElseThrow(() -> new EntityNotFoundException("PatrolPlanned not found for externalId: " + externalId));
    }

    @Override
    @Transactional(readOnly = true)
    public PatrolPlannedDetailDto getDetail(UUID externalId) {
        var scope = userScopeService.getProjectScope();
        var p = patrolPlannedRepository
                .findDetailInScope(externalId, scope.ignoreFilter(), scope.projectIds())
                .orElseThrow(() -> new EntityNotFoundException("Ronda no encontrada"));

        PatrolExecution exec = PatrolRoundRules
                .pick(patrolExecutionRepository.findByPlannedExternalId(externalId))
                .orElse(null);

        RoundState state = PatrolRoundRules.stateOf(
                p.getStartTs(), p.getCancelledAt() != null,
                exec == null ? null : exec.getStatus(),
                OffsetDateTime.now(), startEarlyMinutes, toleranceMinutes);

        Map<Long, CheckpointExecution> byCheckpoint = exec == null ? Map.of()
                : exec.getCheckpointExecutions().stream()
                    .collect(Collectors.toMap(ce -> ce.getCheckpoint().getId(), Function.identity()));

        List<PlannedCheckpointDto> points = patrolCheckpointRepository
                .findActiveOrdered(p.getPatrolId()).stream()
                .map(c -> PlannedCheckpointDto.of(c, byCheckpoint.get(c.getId())))
                .toList();

        List<PlannedPhotoDto> photos = exec == null ? List.of()
                : photoRepository.findForReview(exec.getId()).stream()
                                 .map(PlannedPhotoDto::of)
                                 .toList();

        return PatrolPlannedDetailDto.fromProjection(p, state, toInfo(exec), points, photos);
    }


    @Transactional(readOnly = true)
    public PhotoFile getPhotoFileForReview(UUID plannedExternalId, UUID photoExternalId) {
        var scope = userScopeService.getProjectScope();
        patrolPlannedRepository
                .findDetailInScope(plannedExternalId, scope.ignoreFilter(), scope.projectIds())
                .orElseThrow(() -> new EntityNotFoundException("Ronda no encontrada"));   // fuera de scope = 404

        PatrolExecution exec = PatrolRoundRules
                .pick(patrolExecutionRepository.findByPlannedExternalId(plannedExternalId))
                .orElseThrow(() -> new EntityNotFoundException("La ronda no tiene ejecución"));

        PatrolExecutionPhoto ph = photoRepository
                .findByExternalIdAndPatrolExecutionId(photoExternalId, exec.getId())
                .orElseThrow(() -> new EntityNotFoundException("Foto no encontrada"));

        Path path = patrolImageStorage.resolve(ph.getStorageKey());
        if (!Files.exists(path)) throw new EntityNotFoundException("Archivo no encontrado");
        return new PhotoFile(path, ph.getContentType());
    }



    private static PatrolPlannedDetailDto.ExecutionInfo toInfo(PatrolExecution e) {
        if (e == null) return null;
        Employee emp = e.getEmployee();
        String name = Stream.of(emp.getName(), emp.getFatherSurname())
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" "));
        return new PatrolPlannedDetailDto.ExecutionInfo(
                e.getExternalId(), e.getStartTime(), e.getEndTime(), name, emp.getPhotoUrl());
    }

    private static String fullName(Employee emp) {
        return Stream.of(emp.getName(), emp.getFatherSurname())
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" "));
    }

}
