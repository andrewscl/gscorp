package com.gscorp.dv1.operations.patrol.web.patrols.dto;

import java.util.List;
import java.util.UUID;

public record CreatePatrolRequest (
    UUID siteExternalId,
    String name,
    String description,
    Boolean contingency,
    Integer dayFrom,
    Integer dayTo,
    List<String> scheduleTimes
){}
