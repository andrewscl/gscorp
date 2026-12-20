package com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Index;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;

import java.util.UUID;
import java.time.OffsetDateTime;

import com.gscorp.dv1.operations.patrolexecution.infrastructure.PhotoKind;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution.CheckpointExecution;

import jakarta.persistence.Column;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Entity
@Table(name = "patrol_execution_photos", indexes = {
        @Index(name = "idx_pep_execution", columnList = "patrol_execution_id"),
        @Index(name = "idx_pep_checkpoint", columnList = "checkpoint_execution_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PatrolExecutionPhoto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", nullable = false, unique = true, updatable = false)
    private UUID externalId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patrol_execution_id", nullable = false)
    private PatrolExecution patrolExecution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checkpoint_execution_id")
    private CheckpointExecution checkpointExecution;   // solo si kind = CHECKPOINT

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PhotoKind kind;

    @Column(name = "storage_key", nullable = false, length = 300)
    private String storageKey;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "taken_at", nullable = false)
    private OffsetDateTime takenAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (externalId == null) externalId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now();
        if (takenAt == null) takenAt = now;
        createdAt = now;
    }
}
