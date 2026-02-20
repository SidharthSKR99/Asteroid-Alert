package com.asteroid.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "alert_configurations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertConfiguration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Column(nullable = false)
    private String name;

    @Column(name = "hazardous_only")
    private Boolean hazardousOnly = true;

    @Column(name = "min_diameter_km")
    private BigDecimal minDiameterKm;

    @Column(name = "max_miss_distance_km")
    private BigDecimal maxMissDistanceKm;

    private String severity = "MEDIUM";

    @Column(name = "is_active")
    private Boolean isActive = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}