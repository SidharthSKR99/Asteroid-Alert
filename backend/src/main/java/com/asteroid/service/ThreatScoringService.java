package com.asteroid.service;

import com.asteroid.dto.ThreatScore;
import com.asteroid.model.Asteroid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Threat Risk Scoring Engine — ML-First with Rule-Based Fallback
 * 
 * Strategy:
 * 1. Try Python ML microservice (scikit-learn Random Forest Classifier)
 * 2. If ML service is unavailable → fall back to local weighted model
 * 
 * This dual-path design ensures scoring never fails, even if the ML
 * service is down — a critical production resilience pattern.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThreatScoringService {

    private final MlScoringClient mlClient;

    // --- Fallback weights (sum = 1.0) ---
    private static final double W_MISS_DISTANCE = 0.30;
    private static final double W_DIAMETER = 0.25;
    private static final double W_VELOCITY = 0.20;
    private static final double W_HAZARDOUS = 0.10;
    private static final double W_TIMING = 0.10;
    private static final double W_MAGNITUDE = 0.05;

    // --- Domain thresholds (from CNEOS data ranges) ---
    private static final double MISS_DISTANCE_MAX_KM = 7_500_000.0;
    private static final double DIAMETER_MAX_KM = 10.0;
    private static final double VELOCITY_MAX_KPH = 100_000.0;
    private static final double MAGNITUDE_BRIGHT = 12.0;
    private static final double MAGNITUDE_FAINT = 32.0;

    /**
     * Score an asteroid — ML-first, with rule-based fallback.
     */
    public ThreatScore score(Asteroid asteroid) {
        // --- Try ML Service First ---
        try {
            Map<String, Object> mlResult = mlClient.predict(
                    asteroid.getEstimatedDiameterMaxKm(),
                    asteroid.getMissDistanceKm(),
                    asteroid.getRelativeVelocityKph(),
                    asteroid.getAbsoluteMagnitudeH(),
                    Boolean.TRUE.equals(asteroid.getIsSentryObject()));

            if (mlResult != null) {
                int mlScore = ((Number) mlResult.get("risk_score")).intValue();
                String mlLevel = (String) mlResult.get("risk_level");

                @SuppressWarnings("unchecked")
                Map<String, Object> rawContributions = (Map<String, Object>) mlResult.get("feature_contributions");
                Map<String, BigDecimal> breakdown = new LinkedHashMap<>();
                if (rawContributions != null) {
                    rawContributions.forEach((k, v) -> breakdown.put(k, BigDecimal.valueOf(((Number) v).doubleValue())
                            .setScale(2, RoundingMode.HALF_UP)));
                }

                log.info("ML score for {}: {} ({}) — source: scikit-learn",
                        asteroid.getName(), mlScore, mlLevel);

                return ThreatScore.builder()
                        .score(mlScore)
                        .riskLevel(mlLevel)
                        .breakdown(breakdown)
                        .build();
            }
        } catch (Exception e) {
            log.warn("ML scoring failed for {}, using fallback: {}", asteroid.getName(), e.getMessage());
        }

        // --- Fallback: Rule-Based Scoring ---
        return scoreRuleBased(asteroid);
    }

    /**
     * Rule-based scoring (local, no external dependency).
     * Used as fallback when ML service is unavailable.
     */
    ThreatScore scoreRuleBased(Asteroid asteroid) {
        Map<String, BigDecimal> breakdown = new LinkedHashMap<>();

        double missScore = 0;
        if (asteroid.getMissDistanceKm() != null) {
            double distKm = asteroid.getMissDistanceKm().doubleValue();
            missScore = Math.max(0, (1.0 - distKm / MISS_DISTANCE_MAX_KM) * 100);
        }
        breakdown.put("missDistance", bd(missScore * W_MISS_DISTANCE));

        double diamScore = 0;
        if (asteroid.getEstimatedDiameterMaxKm() != null) {
            double diamKm = asteroid.getEstimatedDiameterMaxKm().doubleValue();
            diamScore = Math.min(100, (diamKm / DIAMETER_MAX_KM) * 100);
        }
        breakdown.put("diameter", bd(diamScore * W_DIAMETER));

        double velScore = 0;
        if (asteroid.getRelativeVelocityKph() != null) {
            double velKph = asteroid.getRelativeVelocityKph().doubleValue();
            velScore = Math.min(100, (velKph / VELOCITY_MAX_KPH) * 100);
        }
        breakdown.put("velocity", bd(velScore * W_VELOCITY));

        double hazScore = Boolean.TRUE.equals(asteroid.getIsPotentiallyHazardous()) ? 100 : 0;
        breakdown.put("hazardousFlag", bd(hazScore * W_HAZARDOUS));

        double timingScore = 0;
        if (asteroid.getCloseApproachDate() != null) {
            long daysUntil = ChronoUnit.DAYS.between(LocalDate.now(), asteroid.getCloseApproachDate());
            if (daysUntil <= 0)
                timingScore = 100;
            else if (daysUntil <= 7)
                timingScore = 90;
            else if (daysUntil <= 30)
                timingScore = 60;
            else if (daysUntil <= 365)
                timingScore = 30;
            else
                timingScore = 10;
        }
        breakdown.put("approachTiming", bd(timingScore * W_TIMING));

        double magScore = 0;
        if (asteroid.getAbsoluteMagnitudeH() != null) {
            double h = asteroid.getAbsoluteMagnitudeH().doubleValue();
            magScore = Math.max(0, Math.min(100,
                    ((MAGNITUDE_FAINT - h) / (MAGNITUDE_FAINT - MAGNITUDE_BRIGHT)) * 100));
        }
        breakdown.put("absoluteMagnitude", bd(magScore * W_MAGNITUDE));

        double rawScore = breakdown.values().stream()
                .mapToDouble(BigDecimal::doubleValue).sum();
        int finalScore = (int) Math.round(Math.min(100, Math.max(0, rawScore)));

        log.debug("Fallback score for {}: {} ({})", asteroid.getName(), finalScore,
                ThreatScore.levelFromScore(finalScore));

        return ThreatScore.builder()
                .score(finalScore)
                .riskLevel(ThreatScore.levelFromScore(finalScore))
                .breakdown(breakdown)
                .build();
    }

    private BigDecimal bd(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
