package com.gscorp.dv1.operations.patrol.infrastructure.patrols;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.gscorp.dv1.operations.patrol.infrastructure.projections.ContingencyRow;

@Repository
public interface PatrolRepository extends JpaRepository<Patrol, Long>{

     @Query("""
            SELECT
                p.id            AS id,
                p.externalId    AS externalId,
                p.name          AS name,
                p.description   AS description,
                s.id            AS siteId,
                s.externalId    AS siteExternalId,
                s.name          AS siteName,
                p.dayFrom       AS dayFrom,
                p.dayTo         AS dayTo,
                p.active        AS active,
                p.contingency   AS contingency
            FROM Patrol p
            JOIN p.site s
            JOIN s.project pr
            WHERE pr.client.id IN :clientIds
    """)
    List<PatrolProjection> findByClientIdsPatrolProjections(
        @Param("clientIds") List<Long> clientIds);


    @Query ("""
        SELECT
            p.id            AS id,
            p.externalId    AS externalId,
            p.name          AS name,
            p.description   AS description,
            s.id            AS siteId,
            s.externalId    AS siteExternalId,
            s.name          AS siteName,
            p.dayFrom       AS dayFrom,
            p.dayTo         AS dayTo,
            p.active        AS active,
            p.contingency   AS contingency
            
        FROM Patrol p
        JOIN p.site s
        WHERE p.id = :id
    """)
    Optional<PatrolProjection> findProjectionById (
                                    @Param("id") Long id);


    @Query ("""
        SELECT
            p.id            AS id,
            p.externalId    AS externalId,
            p.name          AS name,
            p.description   AS description,
            s.id            AS siteId,
            s.externalId    AS siteExternalId,
            s.name          AS siteName,
            p.dayFrom       AS dayFrom,
            p.dayTo         AS dayTo,
            p.active        AS active,
            p.contingency   AS contingency
        FROM Patrol p
        JOIN p.site s
        WHERE p.externalId = :externalId
    """)
    Optional<PatrolProjection> findProjectionByExternalId (
                                    @Param("externalId") UUID externalId);

    @Query ("""
        SELECT p
        FROM Patrol p
        JOIN FETCH p.site s
        WHERE p.externalId = :externalId
    """)
    Optional<Patrol> findByExternalId (
                                    @Param("externalId") UUID externalId);

    @Query ("""
        SELECT p
        FROM Patrol p
        JOIN FETCH p.site s
        WHERE p.active = :active
    """)
    List<Patrol> findAllByActive(@Param("active") Boolean active);


    @Query("""
        SELECT
            p.externalId    AS patrolExternalId,
            p.name          AS name,
            p.description   AS description,
            (SELECT COUNT(cp) FROM PatrolCheckpoint cp
                WHERE cp.patrol = p AND cp.active = true) AS checkpointCount
        FROM Patrol p
        WHERE p.site.id = :siteId
        AND p.contingency = true
        AND p.active = true
        AND EXISTS (SELECT 1 FROM PatrolCheckpoint cp2
                    WHERE cp2.patrol = p AND cp2.active = true)
        ORDER BY p.name
        """)
    List<ContingencyRow> findContingency(@Param("siteId") Long siteId);


    @Query("""
        SELECT p
        FROM Patrol p
        JOIN FETCH p.site s
        JOIN s.project pr
        WHERE p.externalId = :externalId
        AND (:ignoreProjectFilter = true OR pr.id IN :projectIds)
    """)
    Optional<Patrol> findInScopeByExternalId(
            @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
            @Param("projectIds") List<Long> projectIds,
            @Param("externalId") UUID externalId);

    @Query ("""
        SELECT
            p.id AS id, p.externalId AS externalId, p.name AS name,
            p.description AS description, s.id AS siteId,
            s.externalId AS siteExternalId, s.name AS siteName,
            p.dayFrom AS dayFrom, p.dayTo AS dayTo,
            p.active AS active, p.contingency AS contingency
        FROM Patrol p
        JOIN p.site s
        JOIN s.project pr
        WHERE p.externalId = :externalId
        AND (:ignoreProjectFilter = true OR pr.id IN :projectIds)
    """)
    Optional<PatrolProjection> findProjectionByExternalId(
            @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
            @Param("projectIds") List<Long> projectIds,
            @Param("externalId") UUID externalId);

    @Query("""
            SELECT
                p.id            AS id,
                p.externalId    AS externalId,
                p.name          AS name,
                p.description   AS description,
                s.id            AS siteId,
                s.externalId    AS siteExternalId,
                s.name          AS siteName,
                p.dayFrom       AS dayFrom,
                p.dayTo         AS dayTo,
                p.active        AS active,
                p.contingency   AS contingency
            FROM Patrol p
            JOIN p.site s
            JOIN s.project pr
            WHERE (:ignoreProjectFilter = true OR pr.id IN :projectIds)
    """)
    List<PatrolProjection> findInScopePatrolProjections(
            @Param("ignoreProjectFilter") boolean ignoreProjectFilter,
            @Param("projectIds") List<Long> projectIds);

}
