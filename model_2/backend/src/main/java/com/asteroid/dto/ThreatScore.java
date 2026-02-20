package com.asteroid.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Breakdown of a threat risk score.
 * Provides transparency into HOW the score was calculated — essential
 * for explainable AI and for interview discussions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThreatScore {

    /** Composite score 0-100. Higher = more dangerous. */
    private int score;

    /** Risk level derived from score: CRITICAL, HIGH, MEDIUM, LOW, MINIMAL */
    private String riskLevel;

    /** Individual factor contributions (factor name → points contributed) */
    private Map<String, BigDecimal> breakdown;

    /**
     * Derives the risk level from a numeric score.
     *
     * 80-100 → CRITICAL (immediate attention required)
     * 60-79 → HIGH (close monitoring needed)
     * 40-59 → MEDIUM (watch list)
     * 20-39 → LOW (routine tracking)
     * 0-19 → MINIMAL (negligible risk)
     */
    public static String levelFromScore(int score) {
        if (score >= 80)
            return "CRITICAL";
        if (score >= 60)
            return "HIGH";
        if (score >= 40)
            return "MEDIUM";
        if (score >= 20)
            return "LOW";
        return "MINIMAL";
    }
}
