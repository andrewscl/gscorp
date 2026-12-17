package com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution;

import org.springframework.stereotype.Repository;

import com.gscorp.dv1.operations.patrolexecution.application.patrolsexecution.CheckpointExecution;

import org.springframework.data.jpa.repository.JpaRepository;

@Repository
public interface CheckpointExecutionRepository extends JpaRepository<CheckpointExecution, Long> {
    
    boolean existsByCheckpointId(Long checkpointId);

}
