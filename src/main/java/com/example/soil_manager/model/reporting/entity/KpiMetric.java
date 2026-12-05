package com.example.soil_manager.model.reporting.entity;

import com.example.soil_manager.model.experiment.entity.Experiment;
import com.example.soil_manager.model.experiment.entity.Treatment;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.reporting.enums.ReportCategory;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "kpis", schema = "reporting", indexes = {
        @Index(name = "ix_kpi_site_time", columnList = "site_id, computed_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class KpiMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "kpi_id", nullable = false, updatable = false)
    private UUID kpiId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "experiment_id")
    private Experiment experiment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treatment_id")
    private Treatment treatment;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private ReportCategory category;

    @Column(name = "kpi_code", nullable = false, length = 50)
    private String kpiCode;

    @Column(name = "label", nullable = false, length = 120)
    private String label;

    @Column(name = "metric_value", precision = 14, scale = 3)
    private BigDecimal metricValue;

    @Column(name = "display_value", nullable = false, length = 80)
    private String displayValue;

    @Column(name = "unit", length = 30)
    private String unit;

    @Column(name = "delta_text", length = 100)
    private String deltaText;

    @Column(name = "computed_at", nullable = false, updatable = false)
    private Instant computedAt;

    public KpiMetric(
            Site site,
            Experiment experiment,
            Treatment treatment,
            ReportCategory category,
            String kpiCode,
            String label,
            BigDecimal metricValue,
            String displayValue,
            String unit,
            String deltaText
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.experiment = experiment;
        this.treatment = treatment;
        this.category = Objects.requireNonNull(category, "Category is required");
        this.kpiCode = Objects.requireNonNull(kpiCode, "KPI code is required").trim();
        this.label = Objects.requireNonNull(label, "Label is required").trim();
        this.metricValue = metricValue;
        this.displayValue = displayValue == null ? "—" : displayValue.trim();
        this.unit = unit;
        this.deltaText = deltaText;
        this.computedAt = Instant.now();
    }
}
