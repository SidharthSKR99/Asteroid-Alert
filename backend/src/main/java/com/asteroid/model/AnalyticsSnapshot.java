package com.asteroid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Persists per-org position analytics to Postgres.
 * Replaces in-memory BigDecimal fields in AnalyticsConsumer —
 * safe for horizontal scaling.
 */
@Entity
@Table(name = "analytics_snapshots")
@Getter
@Setter
@NoArgsConstructor
public class AnalyticsSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "snapshot_at", nullable = false)
    private OffsetDateTime snapshotAt = OffsetDateTime.now();

    @Column(name = "closest_approach_km")
    private Double closestApproachKm;

    @Column(name = "max_velocity_kph")
    private Double maxVelocityKph;

    @Column(name = "total_updates", nullable = false)
    private Long totalUpdates = 0L;
}
