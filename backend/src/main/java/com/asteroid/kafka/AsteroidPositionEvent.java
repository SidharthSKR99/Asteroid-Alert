package com.asteroid.kafka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event representing a simulated real-time position update from a
 * radar/telescope feed.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AsteroidPositionEvent {
    private UUID asteroidId;
    private String name;
    private BigDecimal currentDistanceKm;
    private BigDecimal velocityKph;
    private BigDecimal approachAngleDeg;
    private LocalDateTime timestamp;
    private UUID organizationId;
}
