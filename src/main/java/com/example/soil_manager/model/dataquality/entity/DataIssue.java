package com.example.soil_manager.model.dataquality.entity;

import com.example.soil_manager.model.dataquality.enums.IssueSeverity;
import com.example.soil_manager.model.dataquality.enums.IssueStatus;
import com.example.soil_manager.model.dataquality.enums.IssueType;
import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.Sensor;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "data_issues", schema = "data_quality", indexes = {
        @Index(name = "ix_data_issue_site_status", columnList = "site_id, status"),
        @Index(name = "ix_data_issue_reading_rule", columnList = "reading_id, rule_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DataIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "issue_id", nullable = false, updatable = false)
    private UUID issueId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "check_id")
    private QualityCheck qualityCheck;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id")
    private QualityRule rule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plot_id")
    private Plot plot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sensor_id")
    private Sensor sensor;

    @Column(name = "reading_id")
    private Long readingId;

    @Enumerated(EnumType.STRING)
    @Column(name = "issue_type", nullable = false, length = 30)
    private IssueType issueType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private IssueSeverity severity = IssueSeverity.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IssueStatus status = IssueStatus.OPEN;

    @Column(name = "observed_value", length = 80)
    private String observedValue;

    @Column(name = "expected_range", length = 120)
    private String expectedRange;

    @Column(name = "summary", nullable = false, length = 300)
    private String summary;

    @Column(name = "detected_at", nullable = false, updatable = false)
    private Instant detectedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_user_id")
    private User resolvedBy;

    @Column(name = "resolution_note", length = 500)
    private String resolutionNote;

    public DataIssue(
            Site site,
            QualityCheck qualityCheck,
            QualityRule rule,
            Plot plot,
            Sensor sensor,
            Long readingId,
            IssueType issueType,
            IssueSeverity severity,
            String observedValue,
            String expectedRange,
            String summary
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.qualityCheck = qualityCheck;
        this.rule = rule;
        this.plot = plot;
        this.sensor = sensor;
        this.readingId = readingId;
        this.issueType = Objects.requireNonNull(issueType, "Issue type is required");
        this.severity = severity == null ? IssueSeverity.MEDIUM : severity;
        this.status = IssueStatus.OPEN;
        this.observedValue = observedValue;
        this.expectedRange = expectedRange;
        this.summary = Objects.requireNonNull(summary, "Summary is required");
        this.detectedAt = Instant.now();
    }

    public void updateResolution(IssueStatus nextStatus, User resolver, String note) {
        Objects.requireNonNull(nextStatus, "Status is required");
        this.status = nextStatus;
        this.resolutionNote = note == null || note.isBlank() ? null : note.trim();
        if (nextStatus == IssueStatus.OPEN) {
            this.resolvedAt = null;
            this.resolvedBy = null;
        } else {
            this.resolvedAt = Instant.now();
            this.resolvedBy = resolver;
        }
    }
}
