package com.example.soil_manager.model.biochar.entity;

import com.example.soil_manager.model.biochar.enums.EnrichmentStatus;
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
@Table(name = "enrichment_batches", schema = "biochar", indexes = {
        @Index(name = "ix_enrichment_batch_site", columnList = "site_id"),
        @Index(name = "ix_enrichment_batch_biochar", columnList = "biochar_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EnrichmentBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "enrichment_id", nullable = false, updatable = false)
    private UUID enrichmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biochar_id", nullable = false)
    private BiocharBatch biocharBatch;

    @Column(name = "batch_code", nullable = false, unique = true, length = 50)
    private String batchCode;

    @Column(name = "biochar_used_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal biocharUsedKg;

    @Column(name = "enrichment_method", nullable = false, length = 150)
    private String enrichmentMethod;

    @Column(name = "additive_details", length = 300)
    private String additiveDetails;

    @Column(name = "duration_hours", nullable = false)
    private Integer durationHours;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private EnrichmentStatus status = EnrichmentStatus.ENRICHING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public EnrichmentBatch(
            Site site,
            BiocharBatch biocharBatch,
            String batchCode,
            BigDecimal biocharUsedKg,
            String enrichmentMethod,
            String additiveDetails,
            Integer durationHours
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.biocharBatch = Objects.requireNonNull(biocharBatch, "Biochar batch is required");
        if (batchCode == null || batchCode.isBlank()) throw new IllegalArgumentException("Batch code is required");
        if (biocharUsedKg == null || biocharUsedKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Biochar used weight must be greater than zero");
        }
        if (enrichmentMethod == null || enrichmentMethod.isBlank()) {
            throw new IllegalArgumentException("Enrichment method is required");
        }
        if (durationHours == null || durationHours < 1) {
            throw new IllegalArgumentException("Enrichment duration must be positive");
        }
        this.batchCode = batchCode.trim();
        this.biocharUsedKg = biocharUsedKg;
        this.enrichmentMethod = enrichmentMethod.trim();
        this.additiveDetails = additiveDetails == null || additiveDetails.isBlank() ? null : additiveDetails.trim();
        this.durationHours = durationHours;
        this.startedAt = Instant.now();
        this.status = EnrichmentStatus.ENRICHING;
    }

    public void updateStatus(EnrichmentStatus nextStatus) {
        Objects.requireNonNull(nextStatus, "Enrichment status is required");
        this.status = nextStatus;
        if ((nextStatus == EnrichmentStatus.QC_REVIEW || nextStatus == EnrichmentStatus.RELEASED) && this.completedAt == null) {
            this.completedAt = Instant.now();
        }
    }

    public boolean isReleased() {
        return this.status == EnrichmentStatus.RELEASED;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (startedAt == null) startedAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
