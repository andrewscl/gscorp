package com.gscorp.dv1.schedulers;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.gscorp.dv1.operations.shifts.application.ShiftService;
import com.gscorp.dv1.operations.patrolplanned.application.PatrolPlannedService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class AutomationScheduler {

    private final ShiftService shiftService;
    private final PatrolPlannedService patrolPlannedService;

    @Scheduled(cron = "0 0 0 * * ?", zone = "America/Santiago")
    public void runDailyShiftProjection() {
        log.info("Iniciando tarea programada: Proyección de turnos a 30 días...");
        shiftService.processApprovedShiftRequests();
        log.info("Tarea programada finalizada con exito.");
    }

    @Scheduled(cron = "0 15 0 * * ?", zone = "America/Santiago")
    public void runDailyPatrolsProjection() {
        log.info("Iniciando tarea programada: Proyección de rondas a 30 días...");
        patrolPlannedService.processActivePatrols();
        log.info("Tarea programada finalizada con exito.");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void projectShiftsOnStartup() {
        try {
            runDailyShiftProjection();
        } catch (Exception e) {
            log.error("No se pudo proyectar los turnos al iniciar", e);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void projectPatrolsOnStartup() {
        try {
            runDailyPatrolsProjection();
        } catch (Exception e) {
            log.error("No se pudo proyectar las rondas al iniciar", e);
        }
    }

    @Scheduled(cron = "0 * * * * ?", zone = "America/Santiago")
    public void updateUncoveredShiftState() {
        shiftService.markUncoveredShiftState();
    }

}
