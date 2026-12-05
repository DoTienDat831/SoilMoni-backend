package com.example.soil_manager.model.biochar.entity;

import com.example.soil_manager.model.biochar.enums.PyrolysisStatus;
import com.example.soil_manager.model.farm.entity.Site;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "biochar_batches", schema = "biochar", indexes = {
        @Index(name = "ix_biochar_batch_site", columnList = "site_id"),
        @Index(name = "ix_biochar_batch_feedstock", columnList = "feedstock_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BiocharBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "biochar_id", nullable = false, updatable = false)
    private UUID biocharId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "feedstock_id", nullable = false)
    private FeedstockBatch feedstock;

    @Column(name = "batch_code", nullable = false, unique = true, length = 50)
    private String batchCode;

    @Column(name = "input_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal inputKg;

    @Column(name = "output_kg", precision = 12, scale = 2)
    private BigDecimal outputKg;

    @Column(name = "pyrolysis_temp_c", nullable = false)
    private Integer pyrolysisTempC;

    @Column(name = "pyrolysis_duration_min", nullable = false)
    private Integer pyrolysisDurationMin;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Column(name = "raw_ph", precision = 5, scale = 2)
    private BigDecimal rawPh;

    @Column(name = "raw_carbon_pct", precision = 5, scale = 2)
    private BigDecimal rawCarbonPct;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PyrolysisStatus status = PyrolysisStatus.PYROLYSIS;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public BiocharBatch(
            Site site,
            FeedstockBatch feedstock,
            String batchCode,
            BigDecimal inputKg,
            Integer pyrolysisTempC,
            Integer pyrolysisDurationMin,
            LocalDate productionDate
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.feedstock = Objects.requireNonNull(feedstock, "Feedstock batch is required");
        if (batchCode == null || batchCode.isBlank()) throw new IllegalArgumentException("Batch code is required");
        if (inputKg == null || inputKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Input weight must be greater than zero");
        }
        if (pyrolysisTempC == null || pyrolysisTempC < 200 || pyrolysisTempC > 1000) {
            throw new IllegalArgumentException("Pyrolysis temperature must be between 200 and 1000°C");
        }
        if (pyrolysisDurationMin == null || pyrolysisDurationMin < 1) {
            throw new IllegalArgumentException("Pyrolysis duration must be positive");
        }
        this.batchCode = batchCode.trim();
        this.inputKg = inputKg;
        this.pyrolysisTempC = pyrolysisTempC;
        this.pyrolysisDurationMin = pyrolysisDurationMin;
        this.productionDate = productionDate == null ? LocalDate.now() : productionDate;
        this.status = PyrolysisStatus.PYROLYSIS;
    }

    public void updatePyrolysisOutcome(
            BigDecimal outputKg,
            BigDecimal rawPh,
            BigDecimal rawCarbonPct,
            PyrolysisStatus status
    ) {
        if (outputKg != null) {
            if (outputKg.compareTo(BigDecimal.ZERO) < 0 || outputKg.compareTo(this.inputKg) > 0) {
                throw new IllegalArgumentException("Output weight must be between 0 and input weight (" + this.inputKg + " kg)");
            }
            this.outputKg = outputKg;
        }
        if (rawPh != null) this.rawPh = rawPh;
        if (rawCarbonPct != null) this.rawCarbonPct = rawCarbonPct;
        if (status != null) this.status = status;
    }

    public BigDecimal getYieldPct() {
        if (outputKg == null || inputKg == null || inputKg.compareTo(BigDecimal.ZERO) == 0) return null;
        return outputKg.multiply(BigDecimal.valueOf(100))
                .divide(inputKg, 1, RoundingMode.HALF_UP);
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
