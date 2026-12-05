package com.example.soil_manager.model.experiment.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "growth_stages", schema = "experiments", indexes = {
        @Index(name = "ix_growth_stage_experiment", columnList = "experiment_id, stage_order")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GrowthStage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "stage_id", nullable = false, updatable = false)
    private UUID stageId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "experiment_id", nullable = false)
    private Experiment experiment;

    @Column(name = "stage_name", nullable = false, length = 100)
    private String stageName;

    @Column(name = "stage_order", nullable = false)
    private int stageOrder;

    @Column(name = "started_at", nullable = false)
    private LocalDate startedAt;

    @Column(name = "ended_at")
    private LocalDate endedAt;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public GrowthStage(
            Experiment experiment,
            String stageName,
            int stageOrder,
            LocalDate startedAt,
            LocalDate endedAt,
            String notes
    ) {
        this.experiment = Objects.requireNonNull(experiment, "Experiment is required");
        update(stageName, stageOrder, startedAt, endedAt, notes);
    }

    public void update(
            String stageName,
            int stageOrder,
            LocalDate startedAt,
            LocalDate endedAt,
            String notes
    ) {
        if (stageName == null || stageName.isBlank()) throw new IllegalArgumentException("Stage name is required");
        if (stageOrder < 1) throw new IllegalArgumentException("Stage order must be at least 1");
        if (startedAt == null) throw new IllegalArgumentException("Start date is required");
        if (endedAt != null && endedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }
        this.stageName = stageName.trim();
        this.stageOrder = stageOrder;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.notes = notes == null || notes.isBlank() ? null : notes.trim();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
