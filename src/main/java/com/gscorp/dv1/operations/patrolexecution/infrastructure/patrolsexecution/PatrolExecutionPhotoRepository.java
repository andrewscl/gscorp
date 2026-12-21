package com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatrolExecutionPhotoRepository extends JpaRepository<PatrolExecutionPhoto, Long> {

    long countByPatrolExecutionId(Long patrolExecutionId);

    long countByCheckpointExecutionId(Long checkpointExecutionId);

    Optional<PatrolExecutionPhoto> findByExternalIdAndPatrolExecutionId(UUID externalId, Long patrolExecutionId);

    List<PatrolExecutionPhoto> findByPatrolExecutionIdOrderByTakenAtAsc(Long patrolExecutionId);

    @Query("""
        select ph from PatrolExecutionPhoto ph
        left join fetch ph.checkpointExecution
        where ph.patrolExecution.id = :executionId
        order by ph.takenAt asc
    """)
    List<PatrolExecutionPhoto> findForReview(@Param("executionId") Long executionId);
}
