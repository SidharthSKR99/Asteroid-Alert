package com.asteroid.service;

import com.asteroid.dto.ThreatScore;
import com.asteroid.model.Asteroid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThreatScoringServiceTest {

    @Mock
    private MlScoringClient mlClient;

    private ThreatScoringService scoringService;

    @BeforeEach
    void setUp() {
        // ML client returns null → forces fallback to rule-based scoring
        when(mlClient.predict(any(), any(), any(), any(), any(Boolean.class))).thenReturn(null);
        scoringService = new ThreatScoringService(mlClient);
    }

    @Test
    @DisplayName("Close, large, fast asteroid scores HIGH or CRITICAL")
    void score_dangerousAsteroid_shouldBeHighOrCritical() {
        Asteroid asteroid = new Asteroid();
        asteroid.setName("Apophis-like");
        asteroid.setMissDistanceKm(BigDecimal.valueOf(31_000));
        asteroid.setEstimatedDiameterMaxKm(BigDecimal.valueOf(0.37));
        asteroid.setRelativeVelocityKph(BigDecimal.valueOf(30_000));
        asteroid.setIsPotentiallyHazardous(true);
        asteroid.setIsSentryObject(false);
        asteroid.setCloseApproachDate(LocalDate.now().plusDays(3));
        asteroid.setAbsoluteMagnitudeH(BigDecimal.valueOf(19.7));

        ThreatScore score = scoringService.score(asteroid);

        assertTrue(score.getScore() >= 60, "Score should be HIGH or CRITICAL, was: " + score.getScore());
        assertNotNull(score.getBreakdown());
        assertEquals(6, score.getBreakdown().size());
    }

    @Test
    @DisplayName("Distant, tiny, slow asteroid scores MINIMAL")
    void score_harmlessAsteroid_shouldBeMinimal() {
        Asteroid asteroid = new Asteroid();
        asteroid.setName("Far-away-rock");
        asteroid.setMissDistanceKm(BigDecimal.valueOf(7_000_000));
        asteroid.setEstimatedDiameterMaxKm(BigDecimal.valueOf(0.005));
        asteroid.setRelativeVelocityKph(BigDecimal.valueOf(5_000));
        asteroid.setIsPotentiallyHazardous(false);
        asteroid.setIsSentryObject(false);
        asteroid.setCloseApproachDate(LocalDate.now().plusYears(2));
        asteroid.setAbsoluteMagnitudeH(BigDecimal.valueOf(30.0));

        ThreatScore score = scoringService.score(asteroid);

        assertTrue(score.getScore() <= 20, "Score should be MINIMAL or LOW, was: " + score.getScore());
        assertEquals("MINIMAL", score.getRiskLevel());
    }

    @Test
    @DisplayName("Score is always between 0 and 100")
    void score_shouldBeInRange() {
        Asteroid asteroid = new Asteroid();
        asteroid.setName("Extreme");
        asteroid.setMissDistanceKm(BigDecimal.ZERO);
        asteroid.setEstimatedDiameterMaxKm(BigDecimal.valueOf(50));
        asteroid.setRelativeVelocityKph(BigDecimal.valueOf(200_000));
        asteroid.setIsPotentiallyHazardous(true);
        asteroid.setIsSentryObject(true);
        asteroid.setCloseApproachDate(LocalDate.now());
        asteroid.setAbsoluteMagnitudeH(BigDecimal.valueOf(10));

        ThreatScore score = scoringService.score(asteroid);

        assertTrue(score.getScore() >= 0 && score.getScore() <= 100,
                "Score out of range: " + score.getScore());
    }

    @Test
    @DisplayName("Null fields don't cause NPE")
    void score_withNullFields_shouldNotThrow() {
        Asteroid asteroid = new Asteroid();
        asteroid.setName("Sparse Data");
        asteroid.setIsPotentiallyHazardous(false);
        asteroid.setIsSentryObject(false);

        assertDoesNotThrow(() -> scoringService.score(asteroid));
        ThreatScore score = scoringService.score(asteroid);
        assertNotNull(score);
        assertEquals("MINIMAL", score.getRiskLevel());
    }

    @Test
    @DisplayName("Risk level thresholds are correct")
    void levelFromScore_shouldReturnCorrectLevels() {
        assertEquals("CRITICAL", ThreatScore.levelFromScore(100));
        assertEquals("CRITICAL", ThreatScore.levelFromScore(80));
        assertEquals("HIGH", ThreatScore.levelFromScore(79));
        assertEquals("HIGH", ThreatScore.levelFromScore(60));
        assertEquals("MEDIUM", ThreatScore.levelFromScore(59));
        assertEquals("MEDIUM", ThreatScore.levelFromScore(40));
        assertEquals("LOW", ThreatScore.levelFromScore(39));
        assertEquals("LOW", ThreatScore.levelFromScore(20));
        assertEquals("MINIMAL", ThreatScore.levelFromScore(19));
        assertEquals("MINIMAL", ThreatScore.levelFromScore(0));
    }
}
