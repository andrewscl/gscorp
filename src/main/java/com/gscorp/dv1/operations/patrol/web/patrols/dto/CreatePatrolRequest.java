package com.gscorp.dv1.operations.patrol.web.patrols.dto;

import java.util.List;

public record CreatePatrolRequest (
    Long siteId,
    String name,
    String description,
    Boolean contingency,
    Integer dayFrom,
    Integer dayTo,
    List<String> scheduleTimes
){}
