package com.gscorp.dv1.operations.patrolexecution.infrastructure.patrolsexecution;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.gscorp.dv1.enums.PatrolExecutionStatus;
import com.gscorp.dv1.hr.employees.infrastructure.Employee;
import com.gscorp.dv1.operations.patrol.infrastructure.patrols.Patrol;
import com.gscorp.dv1.operations.patrolexecution.infrastructure.checkpointsexecution.CheckpointExecution;
import com.gscorp.dv1.operations.patrolplanned.infrastructure.PatrolPlanned;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "patrol_executions", indexes = {
    @Index(name = "ix_patrol_exec_patrol_id", columnList = "patrol_id"),
    @Index(name = "ix_patrol_exec_planned_id", columnList = "patrol_planned_id"),
    @Index(name = "ix_patrol_exec_employee", columnList = "employee_id, start_time")
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class PatrolExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", unique = true,
                        nullable = false, updatable = false)
    private UUID externalId;

    @CreationTimestamp
    @Column(name="start_time", nullable = false, updatable = false)
    private OffsetDateTime startTime;

    @Column(name = "client_start_time")
    private OffsetDateTime clientStartTime;

    @Column(name="end_time")
    private OffsetDateTime endTime;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PatrolExecutionStatus status = PatrolExecutionStatus.IN_PROGRESS;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patrol_id", nullable = false)
    private Patrol patrol;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patrol_planned_id")
    private PatrolPlanned patrolPlanned;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "description", length=255)
    private String description;

    @Column(name="photo_path", length=255)
    private String photoPath;

    @Column(name="video_path", length=255)
    private String videoPath;

    @Column(name="latitude", precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(name="longitude", precision = 11, scale = 8)
    private BigDecimal longitude;

    @CreatedBy
    @Column(nullable = true)
    private String createdBy;

    @LastModifiedBy
    @Column(nullable = true)
    private String updatedBy;

    // Guarda la zona IANA utilizada para interpretar/mostrar la hora (ej. "America/Santiago")
    @Column(name = "client_timezone", length = 64)
    private String clientTimezone;

    // Fuente de la zona (REQUESTED | USER_PROFILE | SYSTEM_DEFAULT)
    @Column(name = "timezone_source", length = 32)
    private String timezoneSource;

    @OneToMany(mappedBy = "patrolExecution", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @OrderBy("checkpointOrder ASC")
    private List<CheckpointExecution> checkpointExecutions = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.externalId == null) this.externalId = UUID.randomUUID();
    }

    public void addCheckpointExecution(CheckpointExecution execution) {
        checkpointExecutions.add(execution);
        execution.setPatrolExecution(this);
    }

}
