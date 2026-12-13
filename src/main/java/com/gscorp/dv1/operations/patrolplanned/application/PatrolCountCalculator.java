package com.gscorp.dv1.operations.patrolplanned.application;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.time.Duration;
import java.time.Instant;

import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedStateRow;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolSiteCountDto;

public final class PatrolCountCalculator {

    private PatrolCountCalculator() {}

    private static int slot(PatrolPlannedStateRow r, OffsetDateTime now, Duration tol) {
        if (Integer.valueOf(1).equals(r.getCompleted()))  return 0;      // completada
        if (Integer.valueOf(1).equals(r.getInProgress())) return 1;      // en curso
        if (r.getStartTs().plus(tol).isBefore(now))       return 2;      // no realizada
        return -1;                                                       // aún en plazo: no cuenta
    }

    public static List<PatrolPlannedCountDto> classify(
        List<PatrolPlannedStateRow> rows, OffsetDateTime now, Duration tolerance
    ) {
        Map<Instant, int[]> byHour = new TreeMap<>();     // [completadas, en curso, no realizadas]
        for (PatrolPlannedStateRow r : rows) {
            int slot;
            if (Integer.valueOf(1).equals(r.getCompleted()))            slot = 0;
            else if (Integer.valueOf(1).equals(r.getInProgress()))      slot = 1;
            else if (r.getStartTs().plus(tolerance).isBefore(now))      slot = 2;
            else continue;                                              // en plazo: no entra en la meta
            Instant hour = r.getStartTs().toInstant().truncatedTo(ChronoUnit.HOURS);
            byHour.computeIfAbsent(hour, h -> new int[3])[slot]++;
        }
        return byHour.entrySet().stream()
            .map(e -> PatrolPlannedCountDto.of(e.getKey().atOffset(ZoneOffset.UTC),
                    e.getValue()[0], e.getValue()[1], e.getValue()[2]))
            .toList();
    }

    public static List<PatrolSiteCountDto> classifyBySite(List<PatrolPlannedStateRow> rows,
                                                        OffsetDateTime now, Duration tol) {
        Map<UUID, int[]> counts = new LinkedHashMap<>();
        Map<UUID, String> names = new HashMap<>();
        for (var r : rows) {
            int slot = slot(r, now, tol);
            if (slot < 0) continue;
            counts.computeIfAbsent(r.getSiteExternalId(), k -> new int[3])[slot]++;
            names.putIfAbsent(r.getSiteExternalId(), r.getSiteName());
        }
        return counts.entrySet().stream()
            .map(e -> PatrolSiteCountDto.of(e.getKey(), names.get(e.getKey()),
                    e.getValue()[0], e.getValue()[1], e.getValue()[2]))
            .toList();
    }

}
