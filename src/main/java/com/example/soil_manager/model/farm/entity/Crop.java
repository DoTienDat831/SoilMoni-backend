package com.example.soil_manager.model.farm.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "crops", schema = "farm")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Crop {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "crop_id", nullable = false, updatable = false)
    private UUID cropId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "scientific_name", length = 200)
    private String scientificName;

    @Column(name = "description", length = 1000)
    private String description;
}
