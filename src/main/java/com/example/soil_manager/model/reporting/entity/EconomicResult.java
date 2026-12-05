package com.example.soil_manager.model.reporting.entity;

import com.example.soil_manager.model.experiment.entity.Experiment;
import com.example.soil_manager.model.experiment.entity.Treatment;
import com.example.soil_manager.model.farm.entity.Site;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "economic_results", schema = "reporting", uniqueConstraints = {
        @UniqueConstraint(name = "uk_economic_experiment_treatment", columnNames = {"experiment_id", "treatment_id"})
}, indexes = {
        @Index(name = "ix_economic_site", columnList = "site_id"),
        @Index(name = "ix_economic_experiment", columnList = "experiment_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EconomicResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "result_id", nullable = false, updatable = false)
    private UUID resultId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "experiment_id", nullable = false)
    private Experiment experiment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treatment_id")
    private Treatment treatment;

    @Column(name = "crop_yield_t_ha", precision = 10, scale = 2)
    private BigDecimal cropYieldTHa;

    @Column(name = "input_cost_per_ha", precision = 12, scale = 2)
    private BigDecimal inputCostPerHa;

    @Column(name = "biochar_cost_per_ton", precision = 12, scale = 2)
    private BigDecimal biocharCostPerTon;

    @Column(name = "revenue_per_ha", precision = 12, scale = 2)
    private BigDecimal revenuePerHa;

    @Column(name = "net_return_per_ha", precision = 12, scale = 2)
    private BigDecimal netReturnPerHa;

    @Column(name = "currency", nullable = false, length = 10)
    private String currency = "USD";

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public EconomicResult(
            Site site,
            Experiment experiment,
            Treatment treatment,
            BigDecimal cropYieldTHa,
            BigDecimal inputCostPerHa,
            BigDecimal biocharCostPerTon,
            BigDecimal revenuePerHa,
            String currency,
            String notes
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.experiment = Objects.requireNonNull(experiment, "Experiment is required");
        this.treatment = treatment;
        updateValues(cropYieldTHa, inputCostPerHa, biocharCostPerTon, revenuePerHa, currency, notes);
    }

    public void updateValues(
            BigDecimal cropYieldTHa,
            BigDecimal inputCostPerHa,
            BigDecimal biocharCostPerTon,
            BigDecimal revenuePerHa,
            String currency,
            String notes
    ) {
        this.cropYieldTHa = cropYieldTHa;
        this.inputCostPerHa = inputCostPerHa;
        this.biocharCostPerTon = biocharCostPerTon;
        this.revenuePerHa = revenuePerHa;
        if (revenuePerHa != null && inputCostPerHa != null) {
            this.netReturnPerHa = revenuePerHa.subtract(inputCostPerHa);
        } else {
            this.netReturnPerHa = null;
        }
        this.currency = (currency == null || currency.isBlank()) ? "USD" : currency.trim().toUpperCase(java.util.Locale.ROOT);
        this.notes = (notes == null || notes.isBlank()) ? null : notes.trim();
        this.updatedAt = Instant.now();
    }

    @PrePersist
    @PreUpdate
    protected void touch() {
        if (updatedAt == null) updatedAt = Instant.now();
    }
}
