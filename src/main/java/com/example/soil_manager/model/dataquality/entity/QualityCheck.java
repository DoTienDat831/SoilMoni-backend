package com.example.soil_manager.model.dataquality.entity;

import com.example.soil_manager.model.farm.entity.Site;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "quality_checks", schema = "data_quality", indexes = {
        @Index(name = "ix_quality_check_site_time", columnList = "site_id, checked_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QualityCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "check_id", nullable = false, updatable = false)
    private UUID checkId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @Column(name = "checked_at", nullable = false, updatable = false)
    private Instant checkedAt;

    @Column(name = "period_from", nullable = false)
    private Instant periodFrom;

    @Column(name = "period_to", nullable = false)
    private Instant periodTo;

    @Column(name = "total_readings", nullable = false)
    private int totalReadings;

    @Column(name = "passed_count", nullable = false)
    private int passedCount;

    @Column(name = "flagged_count", nullable = false)
    private int flaggedCount;

    @Column(name = "rejected_count", nullable = false)
    private int rejectedCount;

    @Column(name = "missing_count", nullable = false)
    private int missingCount;

    @Column(name = "duplicate_count", nullable = false)
    private int duplicateCount;

    @Column(name = "outlier_count", nullable = false)
    private int outlierCount;

    @Column(name = "valid_pct", nullable = false, precision = 5, scale = 1)
    private BigDecimal validPct;

    @Column(name = "active_rule_count", nullable = false)
    private int activeRuleCount;

    @Column(name = "triggered_by", nullable = false, length = 30)
    private String triggeredBy;

    public QualityCheck(
            Site site,
            Instant periodFrom,
            Instant periodTo,
            int totalReadings,
            int passedCount,
            int flaggedCount,
            int rejectedCount,
            int missingCount,
            int duplicateCount,
            int outlierCount,
            int activeRuleCount,
            String triggeredBy
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.checkedAt = Instant.now();
        this.periodFrom = periodFrom;
        this.periodTo = periodTo;
        this.totalReadings = Math.max(0, totalReadings);
        this.passedCount = Math.max(0, passedCount);
        this.flaggedCount = Math.max(0, flaggedCount);
        this.rejectedCount = Math.max(0, rejectedCount);
        this.missingCount = Math.max(0, missingCount);
        this.duplicateCount = Math.max(0, duplicateCount);
        this.outlierCount = Math.max(0, outlierCount);
        this.validPct = this.totalReadings == 0
                ? new BigDecimal("100.0")
                : BigDecimal.valueOf(this.passedCount * 100.0 / this.totalReadings).setScale(1, RoundingMode.HALF_UP);
        this.activeRuleCount = activeRuleCount;
        this.triggeredBy = triggeredBy == null ? "MANUAL" : triggeredBy;
    }
}
