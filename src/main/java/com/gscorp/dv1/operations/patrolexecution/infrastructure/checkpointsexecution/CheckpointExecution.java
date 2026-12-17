package com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpoint;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution.PatrolExecution;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "checkpoint_executions",
    uniqueConstraints = {
        @UniqueConstraint(name = "ux_checkpoint_exec_once", columnNames = {"patrol_execution_id", "checkpoint_id"}),
        @UniqueConstraint(name = "ux_checkpoint_exec_order", columnNames = {"patrol_execution_id", "checkpoint_order"})
    })
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class CheckpointExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", unique = true, nullable = false, updatable = false)
    private UUID externalId;

    // ── FOTO: se copia al iniciar la ronda y no cambia nunca ───────────────
    @Column(name = "checkpoint_order", nullable = false)
    private Integer checkpointOrder;

    @Column(name = "checkpoint_name", nullable = false, length = 255)
    private String checkpointName;

    @Column(name = "planned_latitude", nullable = false, precision = 10, scale = 8)
    private BigDecimal plannedLatitude;

    @Column(name = "planned_longitude", nullable = false, precision = 11, scale = 8)
    private BigDecimal plannedLongitude;

    @Column(name = "expected_arrival")
    private OffsetDateTime expectedArrival;

    @Column(name = "expected_stay_minutes")
    private Integer expectedStayMinutes;

    // ── MARCA: nulo hasta que el guardia marca el punto ────────────────────
    @Column(name = "arrival_time")
    private OffsetDateTime arrivalTime;

    @Column(name = "stay_time")                       // permanencia REAL
    private Integer stayTime;

    @Column(name = "real_latitude", precision = 10, scale = 8)
    private BigDecimal realLatitude;

    @Column(name = "real_longitude", precision = 11, scale = 8)
    private BigDecimal realLongitude;

    @Column(name = "accuracy_m")
    private Double accuracyM;

    @Column(name = "distance_m")
    private Double distanceM;

    @Column(name = "location_ok")
    private Boolean locationOk;

    @Column(length = 255)
    private String notes;

    @CreatedBy
    @Column(name = "created_by")
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patrol_execution_id", nullable = false)
    private PatrolExecution patrolExecution;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "checkpoint_id", nullable = false)
    private PatrolCheckpoint checkpoint;

    @PrePersist
    protected void onCreate() {
        if (this.externalId == null) this.externalId = UUID.randomUUID();
    }
}