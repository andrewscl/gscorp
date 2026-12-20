package com.gscorp.dv1.operations.patrolexecution.application;

import java.nio.file.Path;

public record PhotoFile (
    Path path,
    String contentType
){}
