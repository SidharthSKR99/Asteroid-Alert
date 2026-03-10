package com.asteroid.kafka;

import com.asteroid.dto.ThreatScore;
import com.asteroid.model.Asteroid;
import com.asteroid.model.Organization;
import com.asteroid.repository.AsteroidRepository;
import com.asteroid.service.ThreatScoringService;
import com.asteroid.websocket.WebSocketService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ThreatScoringConsumerTest {

    @Mock
    private AsteroidRepository asteroidRepository;

    @Mock
    private ThreatScoringService scoringService;

    @Mock
    private WebSocketService webSocketService;

    @InjectMocks
    private ThreatScoringConsumer consumer;

    @Test
    @DisplayName("scoreAsteroid saves updated risk score and pushes to WebSocket")
    void scoreAsteroid_savesScoreAndBroadcasts() {
        UUID orgId = UUID.randomUUID();
        UUID asteroidId = UUID.randomUUID();

        Organization org = new Organization();
        org.setId(orgId);

        Asteroid asteroid = new Asteroid();
        asteroid.setId(asteroidId);
        asteroid.setName("Apophis");
        asteroid.setOrganization(org);
        asteroid.setMissDistanceKm(BigDecimal.valueOf(31_000));
        asteroid.setEstimatedDiameterMaxKm(BigDecimal.valueOf(0.37));
        asteroid.setRelativeVelocityKph(BigDecimal.valueOf(30_000));
        asteroid.setIsPotentiallyHazardous(true);
        asteroid.setCloseApproachDate(LocalDate.now().plusDays(3));
        asteroid.setAbsoluteMagnitudeH(BigDecimal.valueOf(19.7));

        ThreatScore score = ThreatScore.builder()
                .score(82)
                .riskLevel("CRITICAL")
                .breakdown(Map.of())
                .build();

        AsteroidEvent event = new AsteroidEvent(
                asteroidId, "Apophis", true,
                BigDecimal.valueOf(0.37), BigDecimal.valueOf(31_000),
                LocalDate.now().plusDays(3), orgId);

        when(asteroidRepository.findById(asteroidId)).thenReturn(Optional.of(asteroid));
        when(scoringService.score(asteroid)).thenReturn(score);

        consumer.scoreAsteroid(event);

        verify(asteroidRepository).save(asteroid);
        verify(webSocketService).sendThreatScore(eq(orgId), eq(score));
        assert asteroid.getRiskScore() == 82;
        assert "CRITICAL".equals(asteroid.getRiskLevel());
    }

    @Test
    @DisplayName("scoreAsteroid silently returns when asteroid is not found (no NPE)")
    void scoreAsteroid_unknownAsteroidId_returnsGracefully() {
        UUID asteroidId = UUID.randomUUID();
        AsteroidEvent event = new AsteroidEvent(
                asteroidId, "Unknown", false,
                BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDate.now(), UUID.randomUUID());

        when(asteroidRepository.findById(asteroidId)).thenReturn(Optional.empty());

        consumer.scoreAsteroid(event);

        verify(scoringService, never()).score(any());
        verify(asteroidRepository, never()).save(any());
        verify(webSocketService, never()).sendThreatScore(any(), any());
    }

    @Test
    @DisplayName("scoreAsteroid catches exception from scoringService without re-throwing")
    void scoreAsteroid_scoringThrows_doesNotPropagate() {
        UUID asteroidId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        Asteroid asteroid = new Asteroid();
        asteroid.setId(asteroidId);
        asteroid.setName("Bad Rock");

        AsteroidEvent event = new AsteroidEvent(
                asteroidId, "Bad Rock", false,
                BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDate.now(), orgId);

        when(asteroidRepository.findById(asteroidId)).thenReturn(Optional.of(asteroid));
        when(scoringService.score(any())).thenThrow(new RuntimeException("ML service down"));

        // Must not propagate the exception (Kafka consumer must not re-enqueue)
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> consumer.scoreAsteroid(event));
        verify(asteroidRepository, never()).save(any());
    }
}
