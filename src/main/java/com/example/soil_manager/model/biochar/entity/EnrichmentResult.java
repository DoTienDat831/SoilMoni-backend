package com.example.soil_manager.model.biochar.entity;

import com.example.soil_manager.model.biochar.enums.SafetyCheckStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "enrichment_results", schema = "biochar", indexes = {
        @Index(name = "ix_enrichment_result_batch", columnList = "enrichment_id, tested_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EnrichmentResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "result_id", nullable = false, updatable = false)
    private UUID resultId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrichment_id", nullable = false)
    private EnrichmentBatch enrichmentBatch;

    @Column(name = "tested_at", nullable = false)
    private Instant testedAt;

    @Column(name = "ph", precision = 5, scale = 2)
    private BigDecimal ph;

    @Column(name = "ec", precision = 6, scale = 2)
    private BigDecimal ec;

    @Column(name = "carbon_pct", precision = 5, scale = 2)
    private BigDecimal carbonPct;

    @Column(name = "moisture_pct", precision = 5, scale = 2)
    private BigDecimal moisturePct;

    @Enumerated(EnumType.STRING)
    @Column(name = "pah_status", nullable = false, length = 20)
    private SafetyCheckStatus pahStatus = SafetyCheckStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "heavy_metals_status", nullable = false, length = 20)
    private SafetyCheckStatus heavyMetalsStatus = SafetyCheckStatus.PENDING;

    @Column(name = "passed", nullable = false)
    private boolean passed;

    @Column(name = "reviewed_by", length = 150)
    private String reviewedBy;

    @Column(name = "notes", length = 500)
    private String notes;

    public EnrichmentResult(
            EnrichmentBatch enrichmentBatch,
            BigDecimal ph,
            BigDecimal ec,
            BigDecimal carbonPct,
            BigDecimal moisturePct,
            SafetyCheckStatus pahStatus,
            SafetyCheckStatus heavyMetalsStatus,
            String reviewedBy,
            String notes
    ) {
        this.enrichmentBatch = Objects.requireNonNull(enrichmentBatch, "Enrichment batch is required");
        this.testedAt = Instant.now();
        this.ph = ph;
        this.ec = ec;
        this.carbonPct = carbonPct;
        this.moisturePct = moisturePct;
        this.pahStatus = pahStatus == null ? SafetyCheckStatus.PENDING : pahStatus;
        this.heavyMetalsStatus = heavyMetalsStatus == null ? SafetyCheckStatus.PENDING : heavyMetalsStatus;
        this.passed = (this.pahStatus == SafetyCheckStatus.COMPLIANT || this.pahStatus == SafetyCheckStatus.PASS)
                && (this.heavyMetalsStatus == SafetyCheckStatus.PASS || this.heavyMetalsStatus == SafetyCheckStatus.COMPLIANT);
        this.reviewedBy = reviewedBy == null || reviewedBy.isBlank() ? null : reviewedBy.trim();
        this.notes = notes == null || notes.isBlank() ? null : notes.trim();
    }
}
