package com.gscorp.dv1.operations.patrolexecution.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

@Slf4j
@Component
@RequiredArgsConstructor
public class PatrolExecutionScheduler {

    private final PatrolExecutionService patrolExecutionService;

    @Scheduled(cron = "0 */10 * * * *", zone = "America/Santiago")
    public void abortStale() {
        try {
            int closed = patrolExecutionService.abortStale();
            if (closed > 0) {
                log.info("Rondas cerradas automáticamente por tiempo máximo: {}", closed);
            }
        } catch (Exception e) {
            log.error("Falló el cierre automático de rondas", e);
        }
    }

}
