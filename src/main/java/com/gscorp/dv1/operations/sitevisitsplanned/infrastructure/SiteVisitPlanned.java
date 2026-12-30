package com.gscorp.dv1.operations.sitevisitsplanned.infrastructure;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.gscorp.dv1.hr.employees.infrastructure.Employee;
import com.gscorp.dv1.operations.sites.infrastructure.Site;
import com.gscorp.dv1.operations.sitevisits.infrastructure.SiteVisitSchedule;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Entity
@Table(name = "site_visit_planned",
    uniqueConstraints = @UniqueConstraint(
        name = "ux_site_visit_planned_schedule_start",
        columnNames = {"site_visit_schedule_id", "start_ts"}),
    indexes = {
        @Index(name = "ix_site_visit_planned_start_ts", columnList = "start_ts"),
        @Index(name = "ix_site_visit_planned_site_id", columnList = "site_id"),
        @Index(name = "ix_site_visit_planned_supervisor_id", columnList = "supervisor_id")
    })
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SiteVisitPlanned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "external_id", unique = true, nullable = false, updatable = false)
    private UUID externalId = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    // Vacío en una visita puntual, sin recurrencia
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_visit_schedule_id")
    private SiteVisitSchedule siteVisitSchedule;

    // Vacío mientras no se asigne
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supervisor_id")
    private Employee supervisor;

    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;

    @Column(name = "start_ts", nullable = false)
    private OffsetDateTime startTs;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    @Column(nullable = false)
    private String createdBy;

    @Column
    private String updatedBy;

    @CreationTimestamp
    @Column(name = "created_at", columnDefinition = "TIMESTAMP WITH TIME ZONE", updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime updatedAt;

}
