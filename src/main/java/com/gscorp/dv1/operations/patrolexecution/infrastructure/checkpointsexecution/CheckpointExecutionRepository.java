package com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution;

import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

@Repository
public interface CheckpointExecutionRepository extends JpaRepository<CheckpointExecution, Long> {
    
    boolean existsByCheckpointId(Long checkpointId);

interface PointCounts { Long getExecutionId(); Long getTotal(); Long getMarked(); }

    @Query("""
        select ce.patrolExecution.id as executionId,
            count(ce) as total,
            sum(case when ce.arrivalTime is not null then 1 else 0 end) as marked
        from CheckpointExecution ce
        where ce.patrolExecution.id in :executionIds
        group by ce.patrolExecution.id
    """)
    List<PointCounts> countByExecutionIds(@Param("executionIds") Collection<Long> executionIds);

}
