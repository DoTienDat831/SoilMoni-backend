package com.example.soil_manager.model.experiment.entity;

import com.example.soil_manager.model.experiment.enums.AmendmentType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "treatments", schema = "experiments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_treatment_experiment_code", columnNames = {"experiment_id", "code"})
}, indexes = {
        @Index(name = "ix_treatment_experiment", columnList = "experiment_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Treatment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "treatment_id", nullable = false, updatable = false)
    private UUID treatmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "experiment_id", nullable = false)
    private Experiment experiment;

    @Column(name = "code", nullable = false, length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "is_control", nullable = false)
    private boolean control;

    @Enumerated(EnumType.STRING)
    @Column(name = "amendment_type", nullable = false, length = 30)
    private AmendmentType amendmentType = AmendmentType.NONE;

    @Column(name = "biochar_dose_value", precision = 10, scale = 2)
    private BigDecimal biocharDoseValue;

    @Column(name = "biochar_dose_unit", length = 30)
    private String biocharDoseUnit;

    @Column(name = "formula_notes", length = 500)
    private String formulaNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Treatment(
            Experiment experiment,
            String code,
            String name,
            boolean control,
            AmendmentType amendmentType,
            BigDecimal biocharDoseValue,
            String biocharDoseUnit,
            String formulaNotes
    ) {
        this.experiment = Objects.requireNonNull(experiment, "Experiment is required");
        update(code, name, control, amendmentType, biocharDoseValue, biocharDoseUnit, formulaNotes);
    }

    public void update(
            String code,
            String name,
            boolean control,
            AmendmentType amendmentType,
            BigDecimal biocharDoseValue,
            String biocharDoseUnit,
            String formulaNotes
    ) {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Treatment code is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Treatment name is required");
        if (biocharDoseValue != null && biocharDoseValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Biochar dose cannot be negative");
        }
        this.code = code.trim().toUpperCase(java.util.Locale.ROOT);
        this.name = name.trim();
        this.control = control;
        this.amendmentType = amendmentType == null ? AmendmentType.NONE : amendmentType;
        this.biocharDoseValue = biocharDoseValue;
        this.biocharDoseUnit = biocharDoseUnit == null || biocharDoseUnit.isBlank() ? null : biocharDoseUnit.trim();
        this.formulaNotes = formulaNotes == null || formulaNotes.isBlank() ? null : formulaNotes.trim();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
