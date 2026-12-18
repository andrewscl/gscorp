package com.gscorp.dv1.operations.patrolplanned.infrastructure;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.gscorp.dv1.operations.patrol.infrastructure.patrols.Patrol;
import com.gscorp.dv1.operations.patrol.infrastructure.schedules.PatrolSchedule;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "patrol_planned",
    uniqueConstraints = @UniqueConstraint(
        name = "ux_patrol_planned_schedule_start",
        columnNames = {"patrol_schedule_id", "start_ts"}),
    indexes = {
        @Index(name = "ix_patrol_planned_start_ts", columnList = "start_ts"),
        @Index(name = "ix_patrol_planned_patrol_id", columnList = "patrol_id")
    })
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatrolPlanned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "external_id", unique=true,
                        nullable=false, updatable=false)
    private UUID externalId = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patrol_id", nullable = false)
    private Patrol patrol;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patrol_schedule_id", nullable = false)
    private PatrolSchedule patrolSchedule;

    @Column(name="planned_date", nullable=false)
    private LocalDate plannedDate;

    @Column(name="start_ts", nullable=false)
    private OffsetDateTime startTs;

    @Column(nullable = false)
    private String createdBy;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    @Column(nullable = true)
    private String updatedBy;

    @CreationTimestamp
    @Column(name = "created_at", columnDefinition = "TIMESTAMP WITH TIME ZONE", updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime updatedAt;


}
