package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.out;
import java.util.List;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PatrolPanelDto (
    String siteName,
    UUID siteExternalId,
    Double siteLatitude,
    Double siteLongitude,
    double geofenceMeters,
    OffsetDateTime serverNow,
    PatrolExecutionViewDto current,
    List<AgendaItemDto> agenda,
    List<ContingencyRouteDto> contingency,
    List<HistoryItemDto> history
){}
