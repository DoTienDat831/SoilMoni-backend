package com.example.soil_manager.model.farm.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "plots", schema = "farm", uniqueConstraints = @UniqueConstraint(name = "uk_plot_site_position", columnNames = {"site_id", "row_index", "column_index"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Plot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "plot_id", nullable = false, updatable = false)
    private UUID plotId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @Column(name = "area_m2", precision = 12, scale = 2)
    private BigDecimal areaM2;

    @Column(name = "row_index", nullable = false)
    private Integer rowIndex;

    @Column(name = "column_index", nullable = false)
    private Integer columnIndex;

    @Column(name = "soil_type", length = 100)
    private String soilType;

    @Column(name = "crop_name", length = 150)
    private String cropName;

    @Column(name = "status", length = 50)
    private String status;
}
