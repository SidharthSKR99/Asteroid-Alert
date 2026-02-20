package com.asteroid.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class ThreatScoreSummary {
    private UUID id;
    private String name;
    private String neoReferenceId;
    private int riskScore;
    private String riskLevel;
    private boolean isPotentiallyHazardous;
    private BigDecimal estimatedDiameterMaxKm;
    private BigDecimal missDistanceKm;
    private String closeApproachDate;
}
