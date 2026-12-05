package com.example.soil_manager.model.experiment.entity;

import com.example.soil_manager.model.biochar.entity.EnrichmentBatch;
import com.example.soil_manager.model.farm.entity.Plot;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "treatment_applications", schema = "experiments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_application_experiment_plot", columnNames = {"experiment_id", "plot_id"})
}, indexes = {
        @Index(name = "ix_application_treatment", columnList = "treatment_id"),
        @Index(name = "ix_application_plot", columnList = "plot_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TreatmentApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "experiment_id", nullable = false)
    private Experiment experiment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "treatment_id", nullable = false)
    private Treatment treatment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plot_id", nullable = false)
    private Plot plot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrichment_batch_id")
    private EnrichmentBatch enrichmentBatch;

    @Column(name = "applied_at", nullable = false)
    private LocalDate appliedAt;

    @Column(name = "actual_dose_value", precision = 10, scale = 2)
    private BigDecimal actualDoseValue;

    @Column(name = "dose_unit", length = 30)
    private String doseUnit;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public TreatmentApplication(
            Experiment experiment,
            Treatment treatment,
            Plot plot,
            EnrichmentBatch enrichmentBatch,
            LocalDate appliedAt,
            BigDecimal actualDoseValue,
            String doseUnit,
            String notes
    ) {
        this.experiment = Objects.requireNonNull(experiment, "Experiment is required");
        this.plot = Objects.requireNonNull(plot, "Plot is required");
        reassign(treatment, enrichmentBatch, appliedAt, actualDoseValue, doseUnit, notes);
    }

    public void reassign(
            Treatment treatment,
            EnrichmentBatch enrichmentBatch,
            LocalDate appliedAt,
            BigDecimal actualDoseValue,
            String doseUnit,
            String notes
    ) {
        this.treatment = Objects.requireNonNull(treatment, "Treatment is required");
        if (enrichmentBatch != null && !enrichmentBatch.isReleased()) {
            throw new IllegalStateException("Only RELEASED enrichment batches can be applied to a plot");
        }
        if (actualDoseValue != null && actualDoseValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Actual dose cannot be negative");
        }
        this.enrichmentBatch = enrichmentBatch;
        this.appliedAt = appliedAt == null ? LocalDate.now() : appliedAt;
        this.actualDoseValue = actualDoseValue;
        this.doseUnit = doseUnit == null || doseUnit.isBlank() ? null : doseUnit.trim();
        this.notes = notes == null || notes.isBlank() ? null : notes.trim();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
