package com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution;

import java.util.UUID;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.gscorp.dv1.enums.PatrolExecutionStatus;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.projections.HistoryRow;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PatrolExecutionRepository
                        extends JpaRepository <PatrolExecution, Long>{

    /** Ejecución con todo lo que necesita la pantalla: ronda, ronda planificada y puntos (ya ordenados). */
    @Query("""
        SELECT e FROM PatrolExecution e
        JOIN FETCH e.patrol p
        LEFT JOIN FETCH e.patrolPlanned pp
        LEFT JOIN FETCH e.checkpointExecutions ce
        WHERE e.externalId = :externalId
        """)
    Optional<PatrolExecution> findFullByExternalId(@Param("externalId") UUID externalId);

    /** Ejecuciones de un empleado en un estado. Devuelve List a propósito (ver nota 2). */
    @Query("""
        SELECT DISTINCT e FROM PatrolExecution e
        JOIN FETCH e.patrol p
        LEFT JOIN FETCH e.patrolPlanned pp
        LEFT JOIN FETCH e.checkpointExecutions ce
        WHERE e.employee.id = :employeeId
          AND e.status = :status
        """)
    List<PatrolExecution> findFullByEmployeeAndStatus(@Param("employeeId") Long employeeId,
                                                      @Param("status") PatrolExecutionStatus status);

    /** Para la agenda: qué rondas planificadas ya tienen ejecución. */
    @Query("""
        SELECT e FROM PatrolExecution e
        WHERE e.patrolPlanned.id IN :plannedIds
        """)
    List<PatrolExecution> findByPlannedIds(@Param("plannedIds") Collection<Long> plannedIds);

    /** ¿Esa ronda planificada ya está siendo ejecutada por alguien? */
    boolean existsByPatrolPlannedIdAndStatus(Long patrolPlannedId, PatrolExecutionStatus status);

    /** Para el abortado automático de rondas olvidadas. */
    List<PatrolExecution> findByStatusAndStartTimeBefore(PatrolExecutionStatus status,
                                                         OffsetDateTime limit);

    @Query("""
        SELECT 
            e.externalId AS executionExternalId,
            p.name       AS patrolName,
            e.startTime  AS startedAt,
            e.endTime    AS endedAt,
            e.status     AS status,
            (SELECT COUNT(c) FROM CheckpointExecution c
                WHERE c.patrolExecution = e AND c.arrivalTime IS NOT NULL) AS marked,
            (SELECT COUNT(c2) FROM CheckpointExecution c2
                WHERE c2.patrolExecution = e) AS total,
            CASE WHEN pp.id IS NULL THEN true ELSE false END AS free,
            CONCAT(emp.name, ' ', emp.fatherSurname) AS executedBy
        FROM PatrolExecution e
        JOIN e.patrol p
        JOIN e.employee emp
        LEFT JOIN e.patrolPlanned pp
        WHERE p.site.id = :siteId
        ORDER BY e.startTime DESC
        """)
    List<HistoryRow> findHistory(@Param("siteId") Long siteId, Pageable pageable);

    boolean existsByPatrolPlannedIdAndStatusIn(Long patrolPlannedId,
                                           Collection<PatrolExecutionStatus> statuses);

    @Query("""
        select e from PatrolExecution e
        join fetch e.employee
        where e.patrolPlanned.externalId = :plannedExternalId
    """)
    List<PatrolExecution> findByPlannedExternalId(@Param("plannedExternalId") UUID plannedExternalId);

    @Query("""
        SELECT e FROM PatrolExecution e
        JOIN FETCH e.employee
        JOIN FETCH e.patrolPlanned
        WHERE e.patrolPlanned.id IN :plannedIds
        """)
    List<PatrolExecution> findWithEmployeeByPlannedIds(@Param("plannedIds") Collection<Long> plannedIds);

}
