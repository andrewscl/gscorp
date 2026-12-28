package com.gscorp.dv1.attendance.application;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.gscorp.dv1.admin.clients.application.ClientService;
import com.gscorp.dv1.attendance.infrastructure.AttendancePunch;
import com.gscorp.dv1.attendance.infrastructure.AttendancePunchProjection;
import com.gscorp.dv1.attendance.infrastructure.AttendancePunchRepo;
import com.gscorp.dv1.attendance.infrastructure.projections.AttendancePunchShortProjection;
import com.gscorp.dv1.attendance.web.dto.AttendancePunchDto;
import com.gscorp.dv1.attendance.web.dto.AttendanceSearchResult;
import com.gscorp.dv1.attendance.web.dto.CreateAttendancePunchRequest;
import com.gscorp.dv1.attendance.web.dto.dashboard.AttendanceCardState;
import com.gscorp.dv1.attendance.web.dto.dashboard.DashboardHeaderInfo;
import com.gscorp.dv1.attendance.web.dto.statistics.AttendancePunchPointDto;
import com.gscorp.dv1.attendance.web.dto.statistics.AttendancesHourlyCountDto;
import com.gscorp.dv1.components.ZoneResolver;
import com.gscorp.dv1.components.dto.ZoneResolutionResult;
import com.gscorp.dv1.enums.AttendanceCardStatus;
import com.gscorp.dv1.hr.employees.application.EmployeeService;
import com.gscorp.dv1.hr.employees.web.dto.EmployeeSelectDto;
import com.gscorp.dv1.operations.shifts.application.ShiftService;
import com.gscorp.dv1.operations.shifts.infrastructure.Shift;
import com.gscorp.dv1.operations.sites.application.SiteService;
import com.gscorp.dv1.operations.sites.web.dto.SiteDto;
import com.gscorp.dv1.users.application.UserScopeService;
import com.gscorp.dv1.users.application.dto.ProjectScope;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendancePunchRepo repo;
    private final SiteService siteService;
    private final EmployeeService employeeService;
    private final ZoneResolver zoneResolver;
    private final ClientService clientService;
    private final ShiftService shiftService;
    private final UserScopeService userScopeService;

    @Value("${attendance.geofence-meters:35}")
    private double geofenceMeters;

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    @Transactional
    public AttendancePunchDto createPunch(
                                UUID userExternalId,
                                CreateAttendancePunchRequest req
        ) {
        ProjectScope scope = userScopeService.getProjectScope();
        ZoneResolutionResult zoneResult = zoneResolver.
                                            resolveZone(userExternalId, req.getClientTimezone());
        ZoneId zone = zoneResult.zoneId();
        var now  = OffsetDateTime.now(zone);
        // anti doble-click: buscar última marcación del usuario
        Optional<AttendancePunchShortProjection> lastOpt = repo.findFirstByUserExternalIdOrderByTsDesc(userExternalId);
        if(lastOpt.isPresent()) {
            AttendancePunchShortProjection last = lastOpt.get();
            long secondsSinceLastPunch = Duration.between(last.getTs(), now).getSeconds();
            if(Math.abs(secondsSinceLastPunch) < 30) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Debes esperar al menos 30 segundos entre marcaciones."
                );
            }
        }
        Double lat = req.getLat();
        Double lon = req.getLon();
        Double acc = req.getAccuracy();
        if (lat == null || lon == null) {
            throw new IllegalArgumentException("lat/lon son obligatorios para crear una marcación");
        }
        SiteDto nearestSite = siteService.findNearestSite(
                                            scope.ignoreFilter(), scope.projectIds(), lat, lon);
        if (nearestSite == null)
                    throw new IllegalStateException("No hay sitios registrados");
        double siteLat = nearestSite.lat();
        double siteLon = nearestSite.lon();
        EmployeeSelectDto employee = employeeService.findEmployeeByUserExternalId(userExternalId);
        if (employee == null) {
            throw new IllegalStateException("El usuario no tiene un empleado asociado");
        }
        String ip = req.getIp();
        String ua = req.getDeviceInfo();
        double dist = siteService.haversineMeters(lat, lon, siteLat, siteLon);
        boolean ok  = dist <= geofenceMeters;
        // Buscar si existe un turno activo cubierto por el usuario
        Optional<Shift> activeShiftOpt = shiftService.findActiveShift(userExternalId, now);
        String nextAction;
        if(activeShiftOpt.isPresent()){
            nextAction = "OUT";
        } else {
            Optional<Shift> plannedShiftOpt = shiftService.findShiftToStart(userExternalId, now);
            System.out.println("Planned shift: " + plannedShiftOpt.orElse(null));
            if (plannedShiftOpt.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No tienes un turno activo ni un turno pendiente por iniciar en este horario."
                );
            }
            nextAction = "IN";
        }
        if (req.getExpectedAction() != null && !req.getExpectedAction().equalsIgnoreCase(nextAction)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "El estado de tu turno cambió. Revisa los botones y vuelve a marcar.");
        }
        AttendancePunch entity = AttendancePunch.builder()
            .siteId(nearestSite.id())
            .employeeId(employee.id())
            .userId(employee.userId())
            .clientTs(req.getClientTs())
            .lat(lat)
            .lon(lon)
            .accuracyM(acc)
            .action(nextAction)
            .locationOk(ok)
            .distanceM(dist)
            .ip(ip)
            .deviceInfo(ua)
            .clientTimezone(req.getClientTimezone())
            .build();
        // Persistir entidad y manejar posibles violaciones de integridad/concurrencia
        AttendancePunch persisted;
        try {
            persisted = repo.save(entity);
            // flush opcional si quieres asegurar que constraints sean validados ahora: repo.flush();
        } catch (DataIntegrityViolationException ex) {
            // Capturar race-conditions (por ejemplo si employee fue asociado por otro hilo) y volver a informar
            throw new IllegalStateException("No se pudo crear la marcación por conflicto de integridad", ex);
        }
        // Determinar el timestamp oficial
        OffsetDateTime punchTs = persisted.getTs() != null ? persisted.getTs() : now;
        // Delegar actualización del estado del turno a ShiftService
        Shift targetShift;
        if("IN".equalsIgnoreCase(nextAction)){
            targetShift = shiftService.assignAndStartShift(userExternalId, punchTs);
        } else {
            targetShift = shiftService.completeShift(userExternalId, punchTs);
        }
        if(targetShift != null){
            persisted.setShiftId(targetShift.getId());
        }
        //Formatear ts para la respuesta (user ts persistido para consistencia)
        OffsetDateTime ts = persisted.getTs() != null ? persisted.getTs() : now;
        String tsFormatted = ts.format(TS_FMT);
        AttendancePunchDto response  = new AttendancePunchDto(
            persisted.getId(),
            persisted.getUserId(),
            employee.id(),
            employee.name(),
            employee.fatherSurname(),
            persisted.getSiteId(),
            nearestSite.name(),
            ts,
            persisted.getLat(),
            persisted.getLon(),
            persisted.getAccuracyM(),
            persisted.getAction(),
            persisted.getLocationOk(),
            persisted.getDistanceM(),
            persisted.getDeviceInfo(),
            persisted.getIp(),
            persisted.getTimezoneSource(),
            persisted.getCreatedAt(),
            persisted.getUpdatedAt(),
            tsFormatted
        );

        return response;
    }


  @Transactional(readOnly = true)
  public Optional<AttendancePunch> lastPunch(Long userId) {
    return repo.findFirstByUserIdOrderByTsDesc(userId);
  }


  /** SERIE por usuario y rango (opcional: acción "IN"/"OUT") */
  @Transactional(readOnly = true)
  public List<AttendancePunchRepo.DayCount> seriesByUser(Long userId, LocalDate from, LocalDate to, String action) {
    return repo.countByDay(from, to, action, userId);
  }


  @Transactional(readOnly = true)
  public long countByClientIdAndDate(Long clientId, LocalDate date) {
    var fromTs = date.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    var toTs   = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).minusNanos(1).toOffsetDateTime();
    return repo.countByClientIdAndTsBetween(clientId, fromTs, toTs);
  }


  @Transactional(readOnly = true)
  public List<AttendancesHourlyCountDto> getHourlyCounts(LocalDate date, String tz, String action, Long userId) {
    // Normalizar action
    String normalizedAction = normalizeAction(action);

    // Resolver ZoneId con fallback a UTC
    ZoneId zone;
    try {
      zone = (tz == null || tz.isBlank()) ? ZoneId.of("UTC") : ZoneId.of(tz);
    } catch (Exception ex) {
      zone = ZoneId.of("UTC");
    }

    // Calcular ventana [from, to) en la zona solicitada
    ZonedDateTime startZ = date.atStartOfDay(zone);
    ZonedDateTime endZ = startZ.plusDays(1);
    OffsetDateTime from = startZ.toOffsetDateTime();
    OffsetDateTime to = endZ.toOffsetDateTime();

    // Llamar al repo (consulta nativa que agrupa por hora dentro del rango)
    var rows = repo.findHourlyCountsForRange(from, to, tz, normalizedAction, userId);

    // Mapear proyección a DTO
    return rows.stream()
        .map(r -> new AttendancesHourlyCountDto(r.getHour(), r.getCnt() == null ? 0L : r.getCnt()))
        .toList();
  }


    public String normalizeAction(String a) {
        if (a == null) return null;
        var t = a.trim();
        return t.isEmpty() ? null : t.toUpperCase();
    }


    @Transactional(readOnly = true)
    public long countByClientIdsAndDate(List<Long> clientIds, LocalDate date, String action, String tz) {
        if (clientIds == null || clientIds.isEmpty()) return 0L;
        if (date == null) return 0L;
        ZoneId zone;
        try {
            zone = (tz == null || tz.isBlank()) ? ZoneId.systemDefault() : ZoneId.of(tz);
        } catch (DateTimeException ex) {
            zone = ZoneId.systemDefault();
        }

        ZonedDateTime startZdt = date.atStartOfDay(zone);
        ZonedDateTime endZdt = startZdt.plusDays(1);

        OffsetDateTime from = startZdt.toOffsetDateTime();
        OffsetDateTime to = endZdt.toOffsetDateTime();

        // llama al repo JPQL que hace JOIN client->project->site->attendance
        return repo.countByClientIdsAndTsBetweenAndAction(clientIds, from, to, action);
    }


    @Transactional(readOnly = true)
    public List<AttendancePunchDto> findByUserAndDateBetween(
              UUID userExternalId,
              LocalDate fromDate,
              LocalDate toDate,
              String clientTz,
              Long siteId,
              Long projectId,
              String action) {

        String normalizedAction = (action == null) ? null : action.trim().toUpperCase();

        List<Long> clientIds = clientService.getClientIdsByUserExternalId(userExternalId);
        if (clientIds == null || clientIds.isEmpty()) {
            log.debug("No clientIds for user {} -> returning zero series for {}..{}", userExternalId, fromDate, toDate);
            return Collections.emptyList();
        }
        ZoneResolutionResult zr = zoneResolver.resolveZone(userExternalId, clientTz);
        ZoneId zone = zr.zoneId();
        // intervalo [start, end)
        OffsetDateTime start = fromDate.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime endExclusive = toDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        // llamar repo que espera OffsetDateTime límites
        List<AttendancePunchProjection> rows = repo
                                                .findByClientIdsAndDateBetween(
                                                    clientIds, start, endExclusive, siteId, projectId, normalizedAction);
        if (rows == null || rows.isEmpty()) {
            log.debug("Attendance search returned 0 rows for userId={} from={} to={}", userExternalId, fromDate, toDate);
            return Collections.emptyList();
        }
        log.debug("Attendance search returned {} rows (sample ids): {}", rows.size(),
                rows.stream().limit(6).map(r -> r.getId()).toList());
        // mapear proyection -> DTO final y formatear según zone
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return rows.stream().map(p -> {
            // Determinar la zona para formateo: preferir la que venga en la proyección (visit created)
            ZoneId displayZone = zone;
            String tzFromRow = p.getClientTimezone();
            if (tzFromRow != null && !tzFromRow.isBlank()) {
                try {
                    displayZone = ZoneId.of(tzFromRow);
                } catch (DateTimeException ex) {
                    log.debug("Invalid clientTimezone '{}' in row id={} - using resolved zone {}"
                                                , tzFromRow, p.getId(), zone);
                    displayZone = zone;
                }
            }
            String formatted = null;
            OffsetDateTime visitOffset = p.getTs();
            if (visitOffset != null) {
                Instant instant = visitOffset.toInstant();
                ZonedDateTime local = instant.atZone(displayZone);
                formatted = local.format(fmt);
            }

            return new AttendancePunchDto(
                p.getId(),
                p.getUserId(),
                p.getEmployeeId(),
                p.getEmployeeName(),
                p.getEmployeeFatherSurname(),
                p.getSiteId(),
                p.getSiteName(),
                p.getTs(),
                p.getLat(),
                p.getLon(),
                p.getAccuracyM(),
                p.getAction(),
                p.getLocationOk(),
                p.getDistanceM(),
                p.getDeviceInfo(),
                p.getIp(),
                p.getTimezoneSource(),
                p.getCreatedAt(),
                p.getUpdatedAt(),
                formatted
            );
        }).collect(Collectors.toList());
    }


    @Transactional(readOnly = true)
    public List<AttendancePunchPointDto> getAttendanceSeriesForUserByDates(
            UUID userExternalId,
            LocalDate fromDate,
            LocalDate toDate,
            ZoneId zone,
            String action,
            Long siteId,
            Long projectId
    ){
      
        if (fromDate == null || toDate == null || zone == null) {
            log.debug("Invalid args to getAttendanceSeriesForUserByDates: fromDate={} toDate={} zone={} action={} siteId={} projectId={}"
            , fromDate, toDate, zone, action, siteId, projectId);
            return List.of();
        }

        List<Long> clientIds = clientService.getClientIdsByUserExternalId(userExternalId);
        if (clientIds == null || clientIds.isEmpty()) {
            // devolver zeros para el rango pedido
            List<AttendancePunchPointDto> empty = new ArrayList<>();
            LocalDate d = fromDate;
            while (!d.isAfter(toDate)) {
                empty.add(new AttendancePunchPointDto(d.toString(), 0L));
                d = d.plusDays(1);
            }
            return empty;
        }

        //Normalizar action
        String normalizedAction = normalizeAction(action);

        // Convertir a OffsetDateTime semi-abierto [fromDate, toDate)
        OffsetDateTime fromOffset = fromDate.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime toOffset = toDate.plusDays(1)
                                        .atStartOfDay(zone).toOffsetDateTime();

        log.debug("Service: fetching attendances userId={} clientIds={} from={} to={} zone={} action={} siteId={} projectId={}"
                                                    , userExternalId, clientIds, fromOffset, toOffset, zone, normalizedAction, siteId, projectId);

        List<AttendancePunchProjection> projections =
                                  repo.findByClientIdsAndDateBetween(
                                      clientIds, fromOffset, toOffset, siteId, projectId, normalizedAction);
        //Mapear projection a Dto
        List<AttendancePunchDto> attPunchsDto =

           (projections == null)
                ? List.of()
                : projections.stream()
                    .map(AttendancePunchDto::fromProjection)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

        //Agrupar por dia
        Map<LocalDate, Long> grouped = attPunchsDto.stream()
                .filter(dto -> dto.ts() != null)
                .collect(Collectors.groupingBy(
                        dto -> dto.ts().toInstant().atZone(zone).toLocalDate(),
                        Collectors.counting()
                ));

        //Construir serie
        List<AttendancePunchPointDto> series = new ArrayList<>();
        LocalDate d = fromDate;
        while (!d.isAfter(toDate)) {
            Long y = grouped.getOrDefault(d, 0L);
            series.add(new AttendancePunchPointDto(d.toString(), y));
            d = d.plusDays(1);
        }

        return series;

      }


    @Transactional(readOnly = true)
    public List<AttendancesHourlyCountDto> getAttendanceSeriesForUserByHours(
            UUID userExternalId,
            LocalDate date,
            ZoneId zone,
            String action,
            Long siteId,
            Long projectId
    ) {
        if (date == null || zone == null) {
            log.debug("Invalid args to getAttendanceSeriesForUserByHours: date={} zone={} action={} siteId={} projectId={}",
                    date, zone, action, siteId, projectId);
            return List.of();
        }

        List<Long> clientIds = clientService.getClientIdsByUserExternalId(userExternalId);
        if (clientIds == null || clientIds.isEmpty()) {
            // devolver 24 filas con ceros
            List<AttendancesHourlyCountDto> empty = new ArrayList<>(24);
            for (int h = 0; h < 24; h++) {
                empty.add(new AttendancesHourlyCountDto(String.format("%02d", h), 0L));
            }
            return empty;
        }

        // Normalizar action (IN/OUT) — si quieres contar todas las marcaciones, permite action == null
        String normalizedAction = normalizeAction(action);

        // Window [date 00:00, next day 00:00) en la zona del cliente
        OffsetDateTime fromOffset = date.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime toOffset = date.plusDays(1).atStartOfDay(zone).toOffsetDateTime();

        log.debug("Service: fetching hourly attendances (punches) userId={} clientIds={} date={} from={} to={} zone={} action={} siteId={} projectId={}",
                userExternalId, clientIds, date, fromOffset, toOffset, zone, normalizedAction, siteId, projectId);

        // Obtener proyecciones de marcaciones (tu repo actual)
        List<AttendancePunchProjection> projections =
                repo.findByClientIdsAndDateBetween(clientIds, fromOffset, toOffset, siteId, projectId, normalizedAction);

        List<AttendancePunchDto> attPunchsDto =
                (projections == null)
                        ? List.of()
                        : projections.stream()
                            .map(AttendancePunchDto::fromProjection)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList());

        // Agrupar por hora local (según zone)
        Map<Integer, Long> groupedByHour = attPunchsDto.stream()
                .filter(dto -> dto.ts() != null)
                .collect(Collectors.groupingBy(
                        dto -> dto.ts().toInstant().atZone(zone).getHour(),
                        Collectors.counting()
                ));

        // Construir serie con 24 puntos "00".."23"
        List<AttendancesHourlyCountDto> series = new ArrayList<>(24);
        for (int h = 0; h < 24; h++) {
            Long count = groupedByHour.getOrDefault(h, 0L);
            series.add(new AttendancesHourlyCountDto(String.format("%02d", h), count));
        }

        // Opcional: log debug con suma total para verificar
        long total = series.stream().mapToLong(s -> s.count()).sum();
        log.debug("Service: hourly punches totalCountForDate={} (date={})", total, date);

        return series;
    }


    @Transactional(readOnly = true)
    public DashboardHeaderInfo getDashboardHeader (UUID userExternalId, String tz) {
        ZoneId zoneId = zoneResolver.resolveZone(userExternalId, tz).zoneId();
        int hour = LocalDateTime.now(zoneId).getHour();

        String greeting = hour < 12
            ? "Buenos días"
            : hour < 18 ? "Buenas tardes" : "Buenas noches";

        String emoji = hour < 12 ? "🌅" : hour < 18 ? "☀️" : "🌙";

        return new DashboardHeaderInfo( greeting, emoji );
    }


    @Transactional(readOnly = true)
    public Page<AttendancePunchDto> getAttendanceTable(
            UUID userExternalId,
            ZoneId zoneId,
            LocalDate fromDate,
            LocalDate toDate,
            Long siteId,
            Long projectId,
            String action,
            int page,
            int size) {

        String normalizedAction =
                (action == null || action.isBlank()) ? null : action.trim().toUpperCase();

        List<Long> clientIds = clientService.getClientIdsByUserExternalId(userExternalId);
        if (clientIds == null || clientIds.isEmpty()) {
            log.debug("No clientIds for user {} -> returning zero series for {}..{}", userExternalId, fromDate, toDate);
            return Page.empty();
        }

        LocalDate today = LocalDate.now(zoneId);
        if (toDate == null) toDate = today;
        if (fromDate == null) fromDate = toDate.minusDays(1);

        OffsetDateTime start = fromDate.atStartOfDay(zoneId).toOffsetDateTime();
        OffsetDateTime endExclusive = toDate.plusDays(1).atStartOfDay(zoneId).toOffsetDateTime();

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(5, size), 200);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "ts"));

        Page<AttendancePunchProjection> projections =
                repo.findPageByClientIdsAndDateBetween(
                    clientIds,
                    start,
                    endExclusive,
                    siteId,
                    projectId,
                    normalizedAction,
                    pageable
            );

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        return projections.map(p -> {
            ZoneId displayZone = zoneId;
            String tzFromRow = p.getClientTimezone();
            if(tzFromRow != null && !tzFromRow.isBlank()) {
                try{
                    displayZone = ZoneId.of(tzFromRow.trim());
                } catch (DateTimeException ex) {
                    log.debug("Invalid clientTimezone '{}' in row id={} - using resolved zone {}", 
                            tzFromRow, p.getId(), zoneId);
                }
            }

            String formatted = null;
            OffsetDateTime dbOffsetTime = p.getTs();

            if (dbOffsetTime != null) {
                ZonedDateTime localTime = dbOffsetTime.atZoneSameInstant(displayZone);
                formatted = localTime.format(fmt);
            }

            return AttendancePunchDto.fromProjection(p, formatted);
        });
    }

    @Transactional(readOnly = true)
    public AttendanceSearchResult getByUserExternalIdAndDateBetween(
            UUID userExternalId,
            LocalDate fromDate,
            LocalDate toDate,
            String clientTz,
            int page,
            int size) {

        String cleanClientTz =
            (clientTz == null || clientTz.isBlank()) ? null : clientTz.trim();
        ZoneResolutionResult zoneResult =
                        zoneResolver.resolveZone(userExternalId, cleanClientTz);
        ZoneId zoneId = zoneResult.zoneId();

        LocalDate today = LocalDate.now(zoneId);
        if (toDate == null) toDate = today;
        if (fromDate == null) fromDate = toDate.minusDays(1);

        if (fromDate.isAfter(toDate)) {
            LocalDate tmp = fromDate;
            fromDate = toDate;
            toDate = tmp;
        }

        OffsetDateTime start = fromDate.atStartOfDay(zoneId).toOffsetDateTime();
        OffsetDateTime endExclusive =
            toDate.plusDays(1).atStartOfDay(zoneId).toOffsetDateTime();

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(5, size), 200);
        Pageable pageable = PageRequest.of(
            safePage, safeSize, Sort.by(Sort.Direction.DESC, "ts"));

        Page<AttendancePunchProjection> projections =
                repo.findByUserExternalIdAndDateBetween(
                    userExternalId,
                    start,
                    endExclusive,
                    pageable
            );
        Page<AttendancePunchDto> result = projections.map(p -> {
            ZoneId displayZone = zoneId;
            String tzFromRow = p.getClientTimezone();
            if(tzFromRow != null && !tzFromRow.isBlank()) {
                try{
                    displayZone = ZoneId.of(tzFromRow.trim());
                } catch (DateTimeException ex) {
                    log.debug("Invalid clientTimezone '{}' in row id={} - using resolved zone {}", 
                            tzFromRow, p.getId(), zoneId);
                }
            }
            String formatted = null;
            OffsetDateTime dbOffsetTime = p.getTs();
            if (dbOffsetTime != null) {
                ZonedDateTime localTime = dbOffsetTime.atZoneSameInstant(displayZone);
                formatted = localTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            }
            return AttendancePunchDto.fromProjection(p, formatted);
        });
        return new AttendanceSearchResult(result, fromDate, toDate);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceCardState getAttendanceCardState(
                                UUID userExternalId,
                                String tz) {
        ZoneId zoneId = zoneResolver.resolveZone(userExternalId, tz).zoneId();
        OffsetDateTime now = OffsetDateTime.now(zoneId);
        String lastPunchText = repo.findFirstByUserExternalIdOrderByTsDesc(userExternalId)
                .map(punch -> {
                    String date = punch.getTs()
                        .atZoneSameInstant(zoneId)
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
                    String action = switch (punch.getAction()) {
                        case "IN" -> "Entrada";
                        case "OUT" -> "Salida";
                        default -> "Acción desconocida";
                    };
                    return "Último marcaje: " + date + " (" + action + ")";
                })
                .orElse("Sin marcaciones registradas.");
        Optional<Shift> active = shiftService.findActiveShift(userExternalId, now);
        if (active.isPresent()) {
            return new AttendanceCardState (
                AttendanceCardStatus.IN_PROGRESS,
                "Registrar salida", "Turno en curso", lastPunchText
            );
        }
        Optional<Shift> planned = shiftService.findShiftToStart(userExternalId, now);
        if (planned.isPresent()) {
            Shift shift = planned.get();
            String startTime = shift.getStartTs()
                                    .atZoneSameInstant(zoneId)
                                    .format(DateTimeFormatter.ofPattern("HH:mm"));
            String statusText = now.isBefore(shift.getStartTs()) 
                                    ? "Próximo turno inicia a las " + startTime
                                    : "Entrada pendiente: el turno comenzó a las " + startTime;
            return new AttendanceCardState (
                AttendanceCardStatus.CHECK_IN,
                "Registrar entrada", statusText, lastPunchText);
        }
        return new AttendanceCardState (
            AttendanceCardStatus.NO_SHIFT, "No hay turno", "No hay turno asignado", lastPunchText
        );
    }

}
