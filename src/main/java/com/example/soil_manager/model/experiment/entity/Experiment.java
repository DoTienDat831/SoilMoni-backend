package com.example.soil_manager.model.experiment.entity;

import com.example.soil_manager.model.experiment.enums.ExperimentStatus;
import com.example.soil_manager.model.farm.entity.Site;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "experiments", schema = "experiments", indexes = {
        @Index(name = "ix_experiment_site", columnList = "site_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Experiment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "experiment_id", nullable = false, updatable = false)
    private UUID experimentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "crop_season", nullable = false, length = 100)
    private String cropSeason;

    @Column(name = "crop_name", length = 150)
    private String cropName;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ExperimentStatus status = ExperimentStatus.DRAFT;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Experiment(
            Site site,
            String name,
            String cropSeason,
            String cropName,
            LocalDate startDate,
            LocalDate endDate,
            ExperimentStatus status,
            String notes
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        update(name, cropSeason, cropName, startDate, endDate, status, notes);
    }

    public void update(
            String name,
            String cropSeason,
            String cropName,
            LocalDate startDate,
            LocalDate endDate,
            ExperimentStatus status,
            String notes
    ) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Experiment name is required");
        if (cropSeason == null || cropSeason.isBlank()) throw new IllegalArgumentException("Crop season is required");
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }
        this.name = name.trim();
        this.cropSeason = cropSeason.trim();
        this.cropName = cropName == null || cropName.isBlank() ? null : cropName.trim();
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status == null ? ExperimentStatus.DRAFT : status;
        this.notes = notes == null || notes.isBlank() ? null : notes.trim();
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
