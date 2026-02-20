package com.asteroid.kafka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AsteroidEvent {
    private UUID asteroidId;
    private String name;
    private Boolean isPotentiallyHazardous;
    private BigDecimal estimatedDiameterKm;
    private BigDecimal missDistanceKm;
    private LocalDate closeApproachDate;
    private UUID organizationId;
}
