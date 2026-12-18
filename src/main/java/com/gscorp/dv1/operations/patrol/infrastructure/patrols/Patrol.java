package com.gscorp.dv1.operations.patrol.infrastructure.patrols;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.gscorp.dv1.operations.patrol.infrastructure.checkpoints.PatrolCheckpoint;
import com.gscorp.dv1.operations.patrol.infrastructure.schedules.PatrolSchedule;
import com.gscorp.dv1.operations.sites.infrastructure.Site;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table (name="patrols", indexes = {
    @Index(name = "ix_patrols_name", columnList = "name"),
    @Index(name = "ix_patrols_site_id", columnList = "site_id")
    })
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Patrol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", unique=true,
                        nullable=false, updatable=false)
    private UUID externalId;

    @Column(nullable=false, length=64)
    private String name;

    @Column(name = "description", length=255)
    private String description;

    @Column(name = "day_from", nullable = false, length = 1)
    private Integer dayFrom;

    @Column(name = "day_to", nullable = false, length = 1)
    private Integer dayTo;

    @Builder.Default
    @Column(nullable=false)
    private Boolean active = true;

    @Builder.Default
    @Column(nullable = false)
    private Boolean contingency = false;

    @CreationTimestamp
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    private OffsetDateTime updatedAt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @Column(nullable = false)
    private String createdBy;

    @Column(nullable = true)
    private String updatedBy;

    @OneToMany(mappedBy = "patrol", cascade = CascadeType.ALL
                                            , orphanRemoval = true)
    @Builder.Default
    private List<PatrolSchedule> schedules = new ArrayList<>();

    @OneToMany(mappedBy = "patrol", cascade = CascadeType.ALL
                                            , orphanRemoval = true)
    @Builder.Default
    private List<PatrolCheckpoint> checkpoints = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.externalId == null) {
            this.externalId = UUID.randomUUID();
        }
    }


    public void addSchedule(PatrolSchedule schedule) {
        schedules.add(schedule);
        schedule.setPatrol(this); // Esto es lo que vincula la FK en la BD
    }

    public void addCheckpoint(PatrolCheckpoint checkpoint) {
        checkpoints.add(checkpoint);
        checkpoint.setPatrol(this);
    }

}
