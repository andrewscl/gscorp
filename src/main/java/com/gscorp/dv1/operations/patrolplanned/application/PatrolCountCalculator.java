package com.gscorp.dv1.operations.patrolplanned.application;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.time.Duration;
import java.time.Instant;

import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedStateRow;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedCountDto;

public final class PatrolCountCalculator {

    private PatrolCountCalculator() {}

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
    
}
