package com.asteroid.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "asteroids")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Asteroid {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Column(name = "neo_reference_id", nullable = false)
    private String neoReferenceId;

    @Column(nullable = false)
    private String name;

    @Column(name = "nasa_jpl_url")
    private String nasaJplUrl;

    @Column(name = "absolute_magnitude_h")
    private BigDecimal absoluteMagnitudeH;

    @Column(name = "estimated_diameter_min_km")
    private BigDecimal estimatedDiameterMinKm;

    @Column(name = "estimated_diameter_max_km")
    private BigDecimal estimatedDiameterMaxKm;

    @Column(name = "is_potentially_hazardous")
    private Boolean isPotentiallyHazardous = false;

    @Column(name = "is_sentry_object")
    private Boolean isSentryObject = false;

    @Column(name = "close_approach_date")
    private LocalDate closeApproachDate;

    @Column(name = "close_approach_date_full")
    private LocalDateTime closeApproachDateFull;

    @Column(name = "relative_velocity_kph")
    private BigDecimal relativeVelocityKph;

    @Column(name = "miss_distance_km")
    private BigDecimal missDistanceKm;

    @Column(name = "orbiting_body")
    private String orbitingBody = "Earth";

    @Column(name = "risk_score")
    private Integer riskScore;

    @Column(name = "risk_level")
    private String riskLevel;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}