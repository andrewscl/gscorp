package com.gscorp.dv1.operations.shifts.infrastructure;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.gscorp.dv1.enums.ShiftStatus;
import com.gscorp.dv1.operations.shiftassignments.infrastructure.ShiftAssignment;
import com.gscorp.dv1.operations.shiftrequests.infrastructure.ShiftRequest;
import com.gscorp.dv1.operations.shifts.infrastructure.projections.ProjectSiteShiftsSummaryProjection;
import com.gscorp.dv1.operations.shifts.infrastructure.projections.ShiftProjection;
import com.gscorp.dv1.operations.shifts.infrastructure.projections.ShiftViewProjection;
import com.gscorp.dv1.operations.shifts.infrastructure.projections.ShiftsCountProjection;

@Repository
public interface ShiftRepository extends JpaRepository<Shift, Long>{

    List<Shift> findBySiteIdAndStartTsBetween(
                                Long siteId, OffsetDateTime from, OffsetDateTime to);

    Optional<Shift> findFirstByShiftRequestExternalIdOrderByShiftDateDesc(UUID externalId);

    @Query(
        value = """
        SELECT
        s.id            AS  id,
        s.externalId    AS  externalId,
        s.shiftDate     AS  shiftDate,
        s.startTs       AS  startTs,
        s.endTs         AS  endTs,
        s.status        AS  status
        FROM Shift s
        JOIN s.shiftRequest sr
        WHERE sr.externalId = :shiftRequestExternalId
        ORDER BY s.shiftDate DESC, s.startTs DESC
    """,
    countQuery = """
        SELECT COUNT(s.id) 
        FROM Shift s 
        JOIN s.shiftRequest sr 
        WHERE sr.externalId = :shiftRequestExternalId
    """
    )
    Page<ShiftProjection> findLastByShiftRequestExternalId(
                @Param("shiftRequestExternalId") UUID shiftRequestExternalId,
                Pageable pageable
                );

    @Query( value = """
        SELECT
            COUNT(sh.id)    AS totalShifts,
            COUNT(CASE WHEN sh.status = 'UNPLANNED' THEN 1 END) AS unplannedShifts,
            COUNT(CASE WHEN sh.status = 'PLANNED' THEN 1 END) AS plannedShifts,
            COUNT(CASE WHEN sh.status = 'IN_PROGRESS' THEN 1 END) AS inProgressShifts,
            COUNT(CASE WHEN sh.status = 'COMPLETED' THEN 1 END) AS completedShifts,
            COUNT(CASE WHEN sh.status = 'CANCELLED' THEN 1 END) AS cancelledShifts,
            COUNT(CASE WHEN sh.status = 'PENDING' THEN 1 END) AS pendingShifts,
            COUNT(CASE WHEN sh.status = 'UNCOVERED' THEN    1 END) AS uncoveredShifts,
            sh.startTs      AS startTs
        FROM Shift sh
        LEFT JOIN sh.site s
        LEFT JOIN s.project p
        WHERE (:ignoreProjectFilter = true OR p.id IN :projectIds)
            AND sh.startTs >= :since
            AND sh.startTs <= :until
        GROUP BY sh.startTs
        """)
    List<ShiftsCountProjection> getShiftsCountLast24Hours (
            @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
            @Param("projectIds") List<Long> projectIds,
            @Param("since") OffsetDateTime since,
            @Param("until") OffsetDateTime until
    );

    @Query ("""
        SELECT s
        FROM Shift s
        WHERE s.shiftRequest = :shiftRequest
        AND s.shiftDate >= :startDate
        ORDER BY s.shiftDate ASC
    """)
    List<Shift> findByShiftRequestAndShiftDateGreaterThanEqual(
                @Param("shiftRequest") ShiftRequest shiftRequest,
                @Param("startDate") LocalDate startDate
    );


    @Query(
        value = """
        SELECT
        s.id            AS  id,
        s.externalId    AS  externalId,
        s.shiftDate     AS  shiftDate,
        s.startTs       AS  startTs,
        s.endTs         AS  endTs,
        s.status        AS  status
        FROM Shift s
        JOIN s.assignment sa
        WHERE sa.externalId = :shiftAssignmentExternalId
        AND s.shiftDate >= CURRENT_DATE
        ORDER BY s.shiftDate ASC, s.startTs ASC
    """
    )
    List<ShiftProjection> findUpcomingByShiftAssignmentExternalId(
                @Param("shiftAssignmentExternalId") UUID shiftAssignmentExternalId,
                Pageable pageable
    );


        @Query(
                value = """
                SELECT
                sh.id               AS id,
                sh.externalId       AS externalId,
                sh.shiftDate        AS shiftDate,
                sh.startTs          AS startTs,
                sh.endTs            AS endTs,
                sh.status           AS status,
                s.name              AS siteName,
                shr.code            AS shiftRequestCode,
                e.name              AS employeeName,
                e.fatherSurname     AS employeeFatherSurname,
                sz.name             AS siteZoneName
                FROM Shift sh
                LEFT JOIN sh.site s
                LEFT JOIN s.project p
                LEFT JOIN sh.shiftRequest shr
                LEFT JOIN shr.siteZone sz
                LEFT JOIN sh.assignment sa
                LEFT JOIN sa.employee e
                WHERE   (:ignoreProjectFilter = true OR p.id IN :projectIds)
                AND     sh.shiftDate >= :startDate
                AND     sh.shiftDate <= :endExclusiveDate
                AND     (:siteExternalId IS NULL OR s.externalId = :siteExternalId)
                AND     (:projectExternalId IS NULL OR p.externalId = :projectExternalId)
                AND     (:shiftRequestExternalId IS NULL OR shr.externalId = :shiftRequestExternalId)
                AND     (:shiftStatus IS NULL OR sh.status = :shiftStatus)
                """,
                countQuery = """
                SELECT COUNT(sh.id)
                FROM Shift sh
                LEFT JOIN sh.site s
                LEFT JOIN s.project p
                LEFT JOIN sh.shiftRequest shr
                WHERE   (:ignoreProjectFilter = true OR p.id IN :projectIds)
                AND     sh.shiftDate >= :startDate
                AND     sh.shiftDate <= :endExclusiveDate
                AND     (:siteExternalId IS NULL OR s.externalId = :siteExternalId)
                AND     (:projectExternalId IS NULL OR p.externalId = :projectExternalId)
                AND     (:shiftRequestExternalId IS NULL OR shr.externalId = :shiftRequestExternalId)
                AND     (:shiftStatus IS NULL OR sh.status = :shiftStatus)
                """
        )
        Page<ShiftProjection> findPageByProjectIds(
                @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
                @Param("projectIds") List<Long> projectIds,
                @Param("startDate") LocalDate startDate,
                @Param("endExclusiveDate") LocalDate endExclusiveDate,
                @Param("siteExternalId") UUID siteExternalId,
                @Param("projectExternalId") UUID projectExternalId,
                @Param("shiftRequestExternalId") UUID shiftRequestExternalId,
                @Param("shiftStatus") ShiftStatus status,
                Pageable pageable
        );

        @Query(
                value = """
                SELECT
                sh.id               AS id,
                sh.externalId       AS externalId,
                sh.shiftDate        AS shiftDate,
                sh.startTs          AS startTs,
                sh.endTs            AS endTs,
                sh.status           AS status,
                s.name              AS siteName,
                shr.code            AS shiftRequestCode,
                e.name              AS employeeName,
                e.fatherSurname     AS employeeFatherSurname,
                sz.name             AS siteZoneName
                FROM Shift sh
                LEFT JOIN sh.site s
                LEFT JOIN s.project p
                LEFT JOIN sh.shiftRequest shr
                LEFT JOIN shr.siteZone sz
                LEFT JOIN sh.assignment sa
                LEFT JOIN sa.employee e
                WHERE   (:ignoreProjectFilter = true OR p.id IN :projectIds)
                AND     sh.startTs >= :startDate
                AND     sh.startTs <= :endExclusiveDate
                AND     (:siteExternalId IS NULL OR s.externalId = :siteExternalId)
                AND     (:projectExternalId IS NULL OR p.externalId = :projectExternalId)
                AND     (:shiftRequestExternalId IS NULL OR shr.externalId = :shiftRequestExternalId)
                AND     (:shiftStatus IS NULL OR sh.status = :shiftStatus)
                """,
                countQuery = """
                SELECT COUNT(sh.id)
                FROM Shift sh
                LEFT JOIN sh.site s
                LEFT JOIN s.project p
                LEFT JOIN sh.shiftRequest shr
                WHERE   (:ignoreProjectFilter = true OR p.id IN :projectIds)
                AND     sh.startTs >= :startDate
                AND     sh.startTs <= :endExclusiveDate
                AND     (:siteExternalId IS NULL OR s.externalId = :siteExternalId)
                AND     (:projectExternalId IS NULL OR p.externalId = :projectExternalId)
                AND     (:shiftRequestExternalId IS NULL OR shr.externalId = :shiftRequestExternalId)
                AND     (:shiftStatus IS NULL OR sh.status = :shiftStatus)
                """
        )
        Page<ShiftProjection> findPageByProjectIdsAndWindow(
                @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
                @Param("projectIds") List<Long> projectIds,
                @Param("startDate") OffsetDateTime startTs,
                @Param("endExclusiveDate") OffsetDateTime endTs,
                @Param("siteExternalId") UUID siteExternalId,
                @Param("projectExternalId") UUID projectExternalId,
                @Param("shiftRequestExternalId") UUID shiftRequestExternalId,
                @Param("shiftStatus") ShiftStatus status,
                Pageable pageable
        );


        List<Shift> findByAssignmentAndShiftDateGreaterThanEqual(
                                            ShiftAssignment assignment,
                                            LocalDate queryShiftDate);

        @Query("""
            SELECT s FROM Shift s 
            WHERE s.status = :status 
            AND s.shiftRequest.externalId = :shiftRequestId 
            AND s.shiftDate >= :startDate 
            ORDER BY s.shiftDate ASC, s.startTs ASC
            LIMIT 1
        """)
        Optional<Shift> findNextUnplannedShift(
                @Param("status") ShiftStatus status,
                @Param("shiftRequestId") UUID shiftRequestId,
                @Param("startDate") LocalDate startDate
        );

        @Query("""
            SELECT
                sh.id                       AS  id,
                sh.externalId               AS  externalId,
                sh.shiftDate                AS  shiftDate,
                sh.startTs                  AS  startTs,
                sh.endTs                    AS  endTs,
                sh.status                   AS  status,
                s.name                      AS  siteName,
                sr.code                     AS  shiftRequestCode,
                e.name                      AS  employeeName,
                e.fatherSurname             AS  employeeFatherSurname
            FROM Shift sh
            LEFT JOIN sh.site s
            LEFT JOIN sh.shiftRequest sr
            LEFT JOIN sh.assignment.employee e
            WHERE (:status IS NULL OR sh.status = :status)
                AND sr.externalId = :shiftRequestExternalId
                AND sh.shiftDate >= :sinceDate
            ORDER BY sh.shiftDate ASC, sh.startTs ASC
        """)
        List<ShiftProjection> findUpcomingShiftsByShiftRequest(
                @Param("status") ShiftStatus status,
                @Param("shiftRequestExternalId") UUID shiftRequestExternalId,
                @Param("sinceDate") LocalDate sinceDate,
                Pageable pageable
        );


        @Query("""
            SELECT
                p.externalId        AS projectExternalId,
                p.name              AS projectName,
                s.externalId        AS siteExternalId,
                s.name              AS siteName,
                COUNT(sh.id) AS shifts,              
                SUM(CASE WHEN sh.status <> 'CANCELLED' THEN 1 ELSE 0 END) AS validShifts,
                SUM(CASE WHEN sh.status IN ('IN_PROGRESS', 'COMPLETED') THEN 1 ELSE 0 END) AS coveredShifts,
                SUM(CASE WHEN sh.status = 'UNCOVERED' THEN 1 ELSE 0 END) AS uncoveredShifts,
                COALESCE (
                    (SUM(CASE WHEN sh.status IN ('IN_PROGRESS', 'COMPLETED') THEN 1.0 ELSE 0.0 END) /
                            NULLIF(SUM(CASE WHEN sh.status <> 'CANCELLED' THEN 1.0 ELSE 0.0 END), 0) )
                , 0.0 ) * 100.0 AS coveredPercentage,
                COALESCE (
                    (SUM(CASE WHEN sh.status = 'UNCOVERED' THEN 1.0 ELSE 0.0 END) /
                            NULLIF(SUM(CASE WHEN sh.status <> 'CANCELLED' THEN 1.0 ELSE 0.0 END), 0) )
                , 0.0 ) * 100.0 AS uncoveredPercentage,
                SUM(CASE WHEN sh.status = 'PLANNED'     THEN 1 ELSE 0 END) AS plannedShifts,
                SUM(CASE WHEN sh.status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS inProgressShifts,
                SUM(CASE WHEN sh.status = 'COMPLETED'   THEN 1 ELSE 0 END) AS completedShifts,
                SUM(CASE WHEN sh.status = 'CANCELLED'   THEN 1 ELSE 0 END) AS cancelledShifts
            FROM Shift sh
            LEFT JOIN sh.site s
            LEFT JOIN s.project p
            LEFT JOIN sh.shiftRequest shr
            WHERE   (:ignoreProjectFilter = true OR p.id IN :projectIds)
                AND     sh.startTs >= :fromTs
                AND     sh.startTs <= :toTs
                AND     (:siteExternalId IS NULL OR s.externalId = :siteExternalId)
                AND     (:projectExternalId IS NULL OR p.externalId = :projectExternalId)
                AND     (:shiftRequestExternalId IS NULL OR shr.externalId = :shiftRequestExternalId)
                AND     (:shiftStatus IS NULL OR sh.status = :shiftStatus)
            GROUP BY p.externalId, p.name, s.externalId, s.name
            ORDER BY p.name ASC, s.name ASC
            """)
        List<ProjectSiteShiftsSummaryProjection> findProjectSiteShiftsLast24HoursSummaryByProjectIds(
                @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
                @Param("projectIds") List<Long> projectIds,
                @Param("fromTs") OffsetDateTime fromTs,
                @Param("toTs") OffsetDateTime toTs,
                @Param("siteExternalId") UUID siteExternalId,
                @Param("projectExternalId") UUID projectExternalId,
                @Param("shiftRequestExternalId") UUID shiftRequestExternalId,
                @Param("shiftStatus") ShiftStatus status
        );

        // Turno en curso que todavía se puede cerrar. No cuenta uno olvidado si la
        // persona ya inició otro turno después.
        @Query("""
            SELECT s
            FROM Shift s
            JOIN s.assignment sa
            JOIN sa.employee e
            JOIN e.user u
            WHERE u.externalId = :userExternalId
                AND s.startTs <= :windowEnd
                AND s.endTs >= :punchTs
                AND s.status IN ('PLANNED', 'UNCOVERED')
            ORDER BY s.startTs DESC, s.id ASC
            LIMIT 1
        """)
        Optional<Shift> findFirstShiftToAssign(
                @Param("userExternalId") UUID userExternalId,
                @Param("punchTs") OffsetDateTime punchTs,
                @Param("windowEnd") OffsetDateTime windowEnd
        );


        @Query("""
            SELECT s
            FROM Shift s
            JOIN s.assignment sa
            JOIN sa.employee e
            JOIN e.user u
            WHERE u.externalId = :userExternalId
                AND s.status = 'IN_PROGRESS'
                AND s.endTs >= :activeSince
                AND NOT EXISTS (
                    SELECT 1
                    FROM Shift later
                    WHERE later.assignment.employee = e
                        AND later.startTs > s.startTs
                        AND later.startExecutionTs IS NOT NULL
                )
            ORDER BY s.startTs DESC, s.id ASC
            LIMIT 1
        """)
        Optional<Shift> findActiveShiftToAssign(
                @Param("userExternalId") UUID userExternalId,
                @Param("activeSince") OffsetDateTime activeSince
        );


        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("""
            UPDATE Shift sh
                SET sh.status = 'UNCOVERED',
                    sh.updatedBy = 'SYSTEM',
                    sh.updatedAt = :now
            WHERE (sh.status IN ('UNPLANNED') OR sh.status IN ('PLANNED'))
                AND sh.startTs < :now
                AND sh.startExecutionTs IS NULL
        """)
        int markUncoveredShiftState(
                @Param("now") OffsetDateTime now
        );


        @Query(
            value = """
            SELECT
            s.id            AS  id,
            s.externalId    AS  externalId,
            s.shiftDate     AS  shiftDate,
            s.startTs       AS  startTs,
            s.endTs         AS  endTs,
            s.status        AS  status,
            site.name       AS  siteName,
            sr.code         AS code,
            e.name          AS  employeeName,
            e.fatherSurname AS  employeeFatherSurname,
            sz.name         AS  siteZoneName
            FROM Shift s
            JOIN s.assignment sa
            JOIN sa.shiftRequest sr
            JOIN sa.employee e
            JOIN s.site site
            JOIN site.siteZones sz
            WHERE sa.employee.externalId = :employeeExternalId
            AND s.startTs >= :now
            AND s.status IN :statuses
            ORDER BY s.startTs ASC
        """
        )
        List<ShiftProjection> findUpcomingByEmployeeExternalId(
                    @Param("employeeExternalId") UUID employeeExternalId,
                    @Param("now") OffsetDateTime now,
                    @Param("statuses") List<ShiftStatus> statuses,
                    Pageable pageable
        );


    @Query("""
        SELECT
            sh.externalId       AS externalId,
            sh.shiftDate        AS shiftDate,
            sh.startTs          AS startTs,
            sh.endTs            AS endTs,
            sh.startExecutionTs AS startExecutionTs,
            sh.endExecutionTs   AS endExecutionTs,
            sh.status           AS status,
            s.id                AS siteId,
            s.name              AS siteName,
            s.timeZone          AS siteTimeZone,
            s.lat               AS siteLat,
            s.lon               AS siteLon,
            sz.name             AS zoneName,
            e.name              AS employeeName,
            e.fatherSurname     AS employeeFatherSurname,
            e.photoUrl          AS employeePhotoUrl,
            pos.name            AS positionName,
            u.externalId        AS userExternalId
        FROM Shift sh
        JOIN sh.site s
        JOIN s.project p
        LEFT JOIN sh.shiftRequest shr
        LEFT JOIN shr.siteZone sz
        LEFT JOIN sh.assignment sa
        LEFT JOIN sa.employee e
        LEFT JOIN e.position pos
        LEFT JOIN e.user u
        WHERE sh.externalId = :externalId
        AND (:ignoreProjectFilter = true OR p.id IN :projectIds)
    """)
    Optional<ShiftViewProjection> findViewInScope(
            @Param("externalId") UUID externalId,
            @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
            @Param("projectIds") List<Long> projectIds);

}
