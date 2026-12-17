package com.gscorp.dv1.operations.patrolexecution.web.dto.patrolsexecution.out;
import java.util.UUID;
public record ContingencyRouteDto (
    UUID patrolExternalId,
    String name,
    String description,
    int checkpointCount
){
    
}
