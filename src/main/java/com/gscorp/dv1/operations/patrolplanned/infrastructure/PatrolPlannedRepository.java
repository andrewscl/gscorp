package com.gscorp.dv1.operations.patrolplanned.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecution;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.AgendaRow;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedDetailProjection;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedProjection;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.projections.PatrolPlannedStateRow;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatrolPlannedRepository extends JpaRepository<PatrolPlanned, Long> {

    @Query("""
        SELECT pp.patrolSchedule.id AS scheduleId,
               pp.startTs           AS startTs
        FROM PatrolPlanned pp
        WHERE pp.patrol.id = :patrolId
          AND pp.startTs >= :start
          AND pp.startTs <  :end
    """)
    List<PlannedKey> findKeys(@Param("patrolId") Long patrolId  ,
                              @Param("start") OffsetDateTime start,
                              @Param("end") OffsetDateTime end);

    interface PlannedKey {
        Long getScheduleId();
        OffsetDateTime getStartTs();
    }


    @Query("""
        SELECT 
            pp.id AS id,
            pp.startTs AS startTs,
            s.externalId AS siteExternalId,
            s.name AS siteName,
            MAX(CASE WHEN e.status = 'COMPLETED'   THEN 1 ELSE 0 END) AS completed,
            MAX(CASE WHEN e.status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS inProgress
        FROM PatrolPlanned pp
        JOIN pp.patrol pa
        JOIN pa.site s
        LEFT JOIN s.project pr
        LEFT JOIN PatrolExecution e ON e.patrolPlanned = pp
        WHERE (:ignoreProjectFilter = true OR pr.id IN :projectIds)
        AND pp.cancelledAt IS NULL
        AND pp.startTs >= :since AND pp.startTs <= :until
        GROUP BY pp.id, pp.startTs, s.externalId, s.name
        ORDER BY pp.startTs
    """)
    List<PatrolPlannedStateRow> findStateRows(@Param("ignoreProjectFilter") boolean ignoreProjectFilter,
            @Param("projectIds") List<Long> projectIds,
            @Param("since") OffsetDateTime since, @Param("until") OffsetDateTime until);

        @Query(
                value = """
                SELECT
                pp.externalId       AS externalId,
                pp.plannedDate      AS plannedDate,
                pp.startTs          AS startTs,
                s.timeZone          AS siteTimeZone,
                s.name              AS siteName,
                s.externalId        AS siteExternalId,
                pp.id               AS id,
                pa.name             AS patrolName,
                pp.cancelledAt      AS cancelledAt
                FROM PatrolPlanned pp
                LEFT JOIN pp.patrol pa
                LEFT JOIN pa.site s
                LEFT JOIN s.project p
                WHERE   (:ignoreProjectFilter = true OR p.id IN :projectIds)
                AND     (:ignoreSiteFilter = true OR s.externalId = :siteExternalId)
                AND     pp.startTs >= :startDate
                AND     pp.startTs <= :endExclusiveDate
                """,
                countQuery = """
                SELECT COUNT(pp.id)
                FROM PatrolPlanned pp
                LEFT JOIN pp.patrol pa
                LEFT JOIN pa.site s
                LEFT JOIN s.project p
                WHERE   (:ignoreProjectFilter = true OR p.id IN :projectIds)
                AND     (:ignoreSiteFilter = true OR s.externalId = :siteExternalId)
                AND     pp.startTs >= :startDate
                AND     pp.startTs <= :endExclusiveDate
                """
        )
        Page<PatrolPlannedProjection> findPageByProjectIds(
                @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
                @Param("projectIds") List<Long> projectIds,
                @Param("startDate") OffsetDateTime startDate,
                @Param("endExclusiveDate") OffsetDateTime endExclusiveDate,
                @Param("ignoreSiteFilter") boolean ignoreSiteFilter,
                @Param("siteExternalId") UUID siteExternalId,
                Pageable pageable
        );


    @Modifying(flushAutomatically = true)
    @Query("""
        DELETE FROM PatrolPlanned pp
        WHERE pp.patrol.id = :patrolId AND pp.startTs > :now
        AND pp.cancelledAt IS NULL
        AND NOT EXISTS (SELECT 1 FROM PatrolExecution e WHERE e.patrolPlanned = pp)
    """)
    int deleteFutureWithoutExecutions(@Param("patrolId") Long patrolId,
                                    @Param("now") OffsetDateTime now);


        @Query ("""
        SELECT
            pp.externalId    AS externalId,
            pp.plannedDate   AS plannedDate,
            pp.startTs       AS startTs,
            s.timeZone       AS siteTimeZone,
            s.name           AS siteName,
            s.externalId     AS siteExternalId
        FROM PatrolPlanned pp
        JOIN pp.patrol pa
        JOIN pa.site s
        JOIN s.project pr
        WHERE pp.externalId = :externalId
            AND (:ignoreProjectFilter = true OR pr.id IN :projectIds)
    """)
    Optional<PatrolPlannedProjection> findProjectionByExternalId (
                                    @Param("externalId") UUID externalId,
                                    @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
                                    @Param("projectIds") List<Long> projectIds);


    @Query("""
        SELECT pp.id          AS id,
            pp.externalId  AS patrolPlannedExternalId,
            p.name         AS patrolName,
            pp.startTs     AS startTs,
            pp.cancelledAt AS cancelledAt
        FROM PatrolPlanned pp
        JOIN pp.patrol p
        WHERE p.site.id = :siteId
        AND p.active = true
        AND EXISTS (SELECT 1 FROM PatrolCheckpoint cp
                    WHERE cp.patrol = p AND cp.active = true)
        AND pp.startTs BETWEEN :from AND :to
        ORDER BY pp.startTs
        """)
    List<AgendaRow> findAgenda(@Param("siteId") Long siteId,
                            @Param("from") OffsetDateTime from,
                            @Param("to") OffsetDateTime to);


    @Query("""
        SELECT pp FROM PatrolPlanned pp
        JOIN FETCH pp.patrol p
        JOIN FETCH p.site
        WHERE pp.externalId = :externalId
        """)
    Optional<PatrolPlanned> findByExternalIdWithPatrolAndSite(@Param("externalId") UUID externalId);


    @Query("""
        SELECT
            pp.externalId AS externalId,
            pa.id         AS patrolId,
            pa.name       AS patrolName,
            s.name        AS siteName,
            s.timeZone    AS siteTimeZone,
            s.lat         AS siteLat,
            s.lon         AS siteLon,
            pp.plannedDate AS plannedDate,
            pp.startTs    AS startTs,
            pp.cancelledAt AS cancelledAt
        FROM PatrolPlanned pp
        JOIN pp.patrol pa
        JOIN pa.site s
        JOIN s.project pr
        WHERE pp.externalId = :externalId
        AND (:ignoreProjectFilter = true OR pr.id IN :projectIds)
    """)
    Optional<PatrolPlannedDetailProjection> findDetailInScope(
            @Param("externalId") UUID externalId,
            @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
            @Param("projectIds") List<Long> projectIds);

    @Query("""
        select e from PatrolExecution e
        join fetch e.employee
        join fetch e.patrolPlanned
        where e.patrolPlanned.id in :plannedIds
    """)
    List<PatrolExecution> findByPlannedIds(@Param("plannedIds") Collection<Long> plannedIds);



}
