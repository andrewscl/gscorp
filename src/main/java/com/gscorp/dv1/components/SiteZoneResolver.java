package com.gscorp.dv1.components;

import lombok.RequiredArgsConstructor;

import java.time.DateTimeException;
import java.time.ZoneId;

import org.springframework.stereotype.Component;

import com.gscorp.dv1.operations.sites.infrastructure.Site;

@Component
@RequiredArgsConstructor
public class SiteZoneResolver {

    private static final ZoneId FALLBACK_ZONE = ZoneId.of("America/Santiago");

    public ZoneId zoneOf(Site site) {
        if (site != null && site.getTimeZone() != null && !site.getTimeZone().isBlank()) {
            try { 
                return ZoneId.of(site.getTimeZone());
            } catch (DateTimeException ignored) { /* zona inválida: se usa la de reserva */ }
        }
        return FALLBACK_ZONE;
    }

}
