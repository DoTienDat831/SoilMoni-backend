package com.example.soil_manager.model.biochar.entity;

import com.example.soil_manager.model.farm.entity.Site;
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
@Table(name = "feedstock_batches", schema = "biochar", indexes = {
        @Index(name = "ix_feedstock_batch_site", columnList = "site_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedstockBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "feedstock_id", nullable = false, updatable = false)
    private UUID feedstockId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @Column(name = "batch_code", nullable = false, unique = true, length = 50)
    private String batchCode;

    @Column(name = "feedstock_type", nullable = false, length = 150)
    private String feedstockType;

    @Column(name = "source_location", length = 200)
    private String sourceLocation;

    @Column(name = "collected_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal collectedKg;

    @Column(name = "remaining_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal remainingKg;

    @Column(name = "moisture_pct", precision = 5, scale = 2)
    private BigDecimal moisturePct;

    @Column(name = "collected_date", nullable = false)
    private LocalDate collectedDate;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public FeedstockBatch(
            Site site,
            String batchCode,
            String feedstockType,
            String sourceLocation,
            BigDecimal collectedKg,
            BigDecimal moisturePct,
            LocalDate collectedDate,
            String notes
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        if (batchCode == null || batchCode.isBlank()) throw new IllegalArgumentException("Batch code is required");
        if (feedstockType == null || feedstockType.isBlank()) throw new IllegalArgumentException("Feedstock type is required");
        if (collectedKg == null || collectedKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Collected weight must be greater than zero");
        }
        this.batchCode = batchCode.trim();
        this.feedstockType = feedstockType.trim();
        this.sourceLocation = sourceLocation == null || sourceLocation.isBlank() ? null : sourceLocation.trim();
        this.collectedKg = collectedKg;
        this.remainingKg = collectedKg;
        this.moisturePct = moisturePct;
        this.collectedDate = collectedDate == null ? LocalDate.now() : collectedDate;
        this.notes = notes == null || notes.isBlank() ? null : notes.trim();
    }

    public void consume(BigDecimal amountKg) {
        if (amountKg == null || amountKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Input weight must be greater than zero");
        }
        if (amountKg.compareTo(this.remainingKg) > 0) {
            throw new IllegalStateException("Requested input exceeds remaining feedstock (" + this.remainingKg + " kg)");
        }
        this.remainingKg = this.remainingKg.subtract(amountKg);
    }

    public void restore(BigDecimal amountKg) {
        if (amountKg == null || amountKg.compareTo(BigDecimal.ZERO) <= 0) return;
        BigDecimal restored = this.remainingKg.add(amountKg);
        this.remainingKg = restored.compareTo(this.collectedKg) > 0 ? this.collectedKg : restored;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
