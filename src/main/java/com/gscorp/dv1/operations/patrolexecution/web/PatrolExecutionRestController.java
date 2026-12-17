package com.gscorp.dv1.operations.patrolexecution.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/patrol-executions")
@RequiredArgsConstructor
public class PatrolExecutionRestController {

    @Value("${geofence.meters:35}")
    private double geofenceMeters;

}
