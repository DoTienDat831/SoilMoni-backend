package com.example.soil_manager.model.reporting.entity;

import com.example.soil_manager.model.experiment.entity.Experiment;
import com.example.soil_manager.model.experiment.entity.Treatment;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.reporting.enums.ReportCategory;
import com.example.soil_manager.model.reporting.enums.ReportFormat;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "reports", schema = "reporting", indexes = {
        @Index(name = "ix_report_site_created", columnList = "site_id, created_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReportRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "report_id", nullable = false, updatable = false)
    private UUID reportId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "experiment_id")
    private Experiment experiment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treatment_id")
    private Treatment treatment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private ReportCategory category;

    @Column(name = "crop_season", nullable = false, length = 100)
    private String cropSeason;

    @Column(name = "model_label", nullable = false, length = 150)
    private String modelLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 20)
    private ReportFormat format;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ReportRecord(
            Site site,
            Experiment experiment,
            Treatment treatment,
            User createdBy,
            String title,
            ReportCategory category,
            String cropSeason,
            String modelLabel,
            ReportFormat format,
            String payloadJson,
            long fileSizeBytes
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.experiment = experiment;
        this.treatment = treatment;
        this.createdBy = Objects.requireNonNull(createdBy, "Creator is required");
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Report title is required");
        this.title = title.trim();
        this.category = Objects.requireNonNull(category, "Category is required");
        this.cropSeason = (cropSeason == null || cropSeason.isBlank()) ? "Current season" : cropSeason.trim();
        this.modelLabel = (modelLabel == null || modelLabel.isBlank()) ? "All models" : modelLabel.trim();
        this.format = Objects.requireNonNull(format, "Format is required");
        this.payloadJson = Objects.requireNonNull(payloadJson, "Payload is required");
        this.fileSizeBytes = Math.max(0L, fileSizeBytes);
        this.createdAt = Instant.now();
    }
}
