package com.gscorp.dv1.operations.patrol.application.patrols;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import com.gscorp.dv1.admin.clients.application.ClientService;
import com.gscorp.dv1.enums.PatrolScheduleStatus;
import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpoint;
import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpointProjection;
import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpointRepository;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.Patrol;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.PatrolProjection;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.PatrolRepository;
import com.gscorp.dv1.operations.patrol.infrastructure.schedules.PatrolSchedule;
import com.gscorp.dv1.operations.patrol.infrastructure.schedules.PatrolScheduleProjection;
import com.gscorp.dv1.operations.patrol.infrastructure.schedules.PatrolScheduleRepository;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.CreatePatrolRequest;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.PatrolDto;
import com.gscorp.dv1.operations.patrol.web.patrols.dto.UpdatePatrolRequest;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution.CheckpointExecutionRepository;
import com.gscorp.dv1.operations.patrolplanned.application.PatrolPlannedService;
import com.gscorp.dv1.operations.sites.infrastructure.Site;
import com.gscorp.dv1.operations.sites.infrastructure.SiteRepository;
import com.gscorp.dv1.users.application.UserScopeService;
import com.gscorp.dv1.users.application.dto.ProjectScope;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatrolServiceImpl implements PatrolService {

    private final PatrolRepository patrolRepository;
    private final PatrolScheduleRepository patrolScheduleRepository;
    private final PatrolCheckpointRepository patrolCheckpointRepository;
    private final PatrolPlannedService patrolPlannedService;
    private final CheckpointExecutionRepository checkpointExecutionRepository;
    private final ClientService clientService;
    private final SiteRepository siteRepository;
    private final UserScopeService userScopeService;

    @Override
    @Transactional(readOnly = true)
    public List<PatrolDto> getPatrolsByUserExternalUserId(UUID userExternalId) {

        List<Long> clientIds = clientService.getClientIdsByUserExternalId(userExternalId);
        if (clientIds == null || clientIds.isEmpty()) {
            throw new IllegalArgumentException(
                "User with ID " + userExternalId + " is not associated with any clients."
            );
        }

        List<PatrolProjection> patrolProjections = patrolRepository
                                    .findByClientIdsPatrolProjections(clientIds);
        if(patrolProjections == null || patrolProjections.isEmpty()) {
            log.info("No patrols found for user ID: {}", userExternalId);
            return Collections.emptyList();
        }

        List<PatrolDto> patrolDtos = patrolProjections.stream()
                                            .map(PatrolDto::fromProjection)
                                            .toList();

        return patrolDtos;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatrolDto> getInScopePatrols() {
        ProjectScope scope = userScopeService.getProjectScope();
        return patrolRepository
                .findInScopePatrolProjections(scope.ignoreFilter(), scope.projectIds())
                .stream()
                .map(PatrolDto::fromProjection)
                .toList();
    }

    @Override
    @Transactional
    public PatrolDto savePatrol (CreatePatrolRequest request, Long userId){

        ProjectScope scope = userScopeService.getProjectScope();
        Site site = siteRepository
                .findByExternalId(scope.ignoreFilter(), scope.projectIds(), request.siteExternalId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "No site found with external ID: " + request.siteExternalId()));
        Set<LocalTime> times = new LinkedHashSet<>();
        if (request.scheduleTimes() != null) {
            for (String t : request.scheduleTimes()) {
                if (t == null || t.isBlank()) continue;
                try {
                    times.add(LocalTime.parse(t.trim()));
                } catch (DateTimeParseException e) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Horario inválido: " + t);
                }
            }
        }
        Patrol patrol = Patrol.builder()
                                .name(request.name())
                                .description(request.description())
                                .contingency(Boolean.TRUE.equals(request.contingency()))
                                .dayFrom(request.dayFrom())
                                .dayTo(request.dayTo())
                                .active(true)
                                .site(site)
                                .createdBy(userId.toString())
                                .updatedBy(userId.toString())
                                .build();
        Patrol saved = patrolRepository.save(patrol);
        for (LocalTime time : times) {
            patrolScheduleRepository.save(PatrolSchedule.builder()
                    .externalId(UUID.randomUUID())
                    .startTime(time)
                    .active(true)
                    .status(PatrolScheduleStatus.SCHEDULED)
                    .patrol(saved)
                    .build());
        }
        patrolPlannedService.resyncFuture(patrol, userId.toString());
        PatrolProjection savedProjection = patrolRepository
                                .findProjectionById(saved.getId())
            .orElseThrow(() ->
                new EntityNotFoundException(
                "Failed to retrieve saved patrol with ID: "
                + saved.getId()
            ));
        List<PatrolScheduleProjection> schedules = patrolScheduleRepository
                .findByPatrolId(savedProjection.getId());
        List<PatrolCheckpointProjection> checkpoints = patrolCheckpointRepository
                .findByPatrolIdOrderByCheckpointOrderAsc(savedProjection.getId());
        return PatrolDto.fromProjection(savedProjection, schedules, checkpoints);
    }


    @Override
    @Transactional(readOnly = true)
    public PatrolDto getPatrolByExternalId(UUID externalId) {
        PatrolProjection patrolProjection = patrolRepository.findProjectionByExternalId(externalId)
                .orElseThrow(() ->
                    new EntityNotFoundException(
                            "No patrol found with external ID: " + externalId)
                );
        List<PatrolScheduleProjection> schedules = patrolScheduleRepository
                .findByPatrolId(patrolProjection.getId());
        List<PatrolCheckpointProjection> checkpoints = patrolCheckpointRepository
                .findByPatrolIdOrderByCheckpointOrderAsc(patrolProjection.getId());
        return PatrolDto.fromProjection(
                            patrolProjection, schedules, checkpoints);
    }


    @Override
    @Transactional
    public PatrolDto updatePatrol(
        UUID externalId, UpdatePatrolRequest request, String username
    ) {

        ProjectScope scope = userScopeService.getProjectScope();
        Patrol patrol = patrolRepository
                .findInScopeByExternalId(scope.ignoreFilter(), scope.projectIds(), externalId)
                .orElseThrow(() -> new EntityNotFoundException(
                            "No patrol found with external ID: " + externalId));

        boolean wasContingency = Boolean.TRUE.equals(patrol.getContingency());
        boolean contingencyChanged = request.contingency() != null
                && request.contingency() != wasContingency;

        boolean changed = !Objects.equals(patrol.getDayFrom(), request.dayFrom())
                || !Objects.equals(patrol.getDayTo(), request.dayTo());
        if (request.active() != null && !request.active().equals(patrol.getActive())) {
            changed = true;
        }

        patrol.setName(request.name());
        patrol.setDescription(request.description());
        patrol.setDayFrom(request.dayFrom());
        patrol.setDayTo(request.dayTo());
        if (request.active() != null) patrol.setActive(request.active());
        if (contingencyChanged) patrol.setContingency(request.contingency());
        patrol.setUpdatedBy(username);

        // 3) HORARIOS: nunca se borran; se desactivan o se crean
        if (request.schedules() != null) {
            Map<LocalTime, Boolean> desired = new LinkedHashMap<>();
            for (var dto : request.schedules()) {
                if (dto.startTime() == null) continue;
                boolean want = !Boolean.FALSE.equals(dto.active());
                desired.put(dto.startTime(), want || Boolean.TRUE.equals(desired.get(dto.startTime())));
            }
            for (var entry : desired.entrySet()) {
                Optional<PatrolSchedule> existing =
                        patrolScheduleRepository.findByPatrolIdAndStartTime(patrol.getId(), entry.getKey());
                if (existing.isPresent()) {
                    PatrolSchedule s = existing.get();
                    if (!Objects.equals(s.getActive(), entry.getValue())) {
                        s.setActive(entry.getValue());
                        s.setUpdatedBy(username);
                        changed = true;
                    }
                } else if (entry.getValue()) {
                    patrolScheduleRepository.save(PatrolSchedule.builder()
                            .startTime(entry.getKey()).active(true)
                            .patrol(patrol).createdBy(username).build());
                    changed = true;
                }
            }
        }


        if (request.checkpoints() != null) {
            for (var dto : request.checkpoints()) {
                PatrolCheckpoint cp = null;
                if (StringUtils.hasText(dto.externalId())) {
                    try {
                        cp = patrolCheckpointRepository
                                .findByExternalIdAndPatrolId(UUID.fromString(dto.externalId()), patrol.getId())
                                .orElse(null);
                    } catch (IllegalArgumentException ignored) { }
                }

                if (Boolean.TRUE.equals(dto.deleted())) {
                    if (cp != null) {
                        if (checkpointExecutionRepository.existsByCheckpointId(cp.getId())) {
                            cp.setActive(false);                 // tiene historial: se conserva
                        } else {
                            patrolCheckpointRepository.delete(cp);
                        }
                    }
                    continue;
                }

                if (cp != null) {
                    cp.setName(dto.name());
                    cp.setDescription(dto.description());
                    cp.setLatitude(dto.latitude());
                    cp.setLongitude(dto.longitude());
                    cp.setCheckpointOrder(dto.checkpointOrder());
                    cp.setStayTime(dto.stayTime());
                    cp.setMinutesToReach(dto.minutesToReach());
                    if (dto.active() != null) cp.setActive(dto.active());
                } else if (dto.name() != null && !dto.name().isBlank()) {
                    patrolCheckpointRepository.save(PatrolCheckpoint.builder()
                            .externalId(UUID.randomUUID())
                            .name(dto.name()).description(dto.description())
                            .latitude(dto.latitude()).longitude(dto.longitude())
                            .checkpointOrder(dto.checkpointOrder())
                            .stayTime(dto.stayTime()).minutesToReach(dto.minutesToReach())
                            .active(dto.active() != null ? dto.active() : true)
                            .patrol(patrol).build());
                }
            }
        }

        patrolRepository.save(patrol);

        if (changed) {
            patrolPlannedService.resyncFuture(patrol, username);
        }

        PatrolProjection patrolProjection = patrolRepository
                .findProjectionByExternalId(scope.ignoreFilter(), scope.projectIds(), externalId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No patrol found with external ID: " + externalId));

        List<PatrolScheduleProjection> schedules = patrolScheduleRepository
                .findByPatrolId(patrol.getId());

        List<PatrolCheckpointProjection> checkpoints = patrolCheckpointRepository
                .findByPatrolIdOrderByCheckpointOrderAsc(patrol.getId());

        return PatrolDto.fromProjection(
                            patrolProjection, schedules, checkpoints);
    }

}
