package com.gscorp.dv1.operations.patrolplanned.web.dto;

import java.util.UUID;

public record PatrolSiteCountDto (
    UUID siteExternalId,
    String siteName,
    int dueRounds,
    int completedRounds,
    int missedRounds
){
    public static PatrolSiteCountDto of(
        UUID siteExternalId,
        String siteName,
        int dueRounds,
        int completedRounds,
        int missedRounds
    ) {
        return new PatrolSiteCountDto(
            siteExternalId,
            siteName,
            dueRounds,
            completedRounds,
            missedRounds);
    }
}
