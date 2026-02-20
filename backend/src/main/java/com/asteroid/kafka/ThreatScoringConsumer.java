package com.asteroid.kafka;

import com.asteroid.model.Asteroid;
import com.asteroid.repository.AsteroidRepository;
import com.asteroid.websocket.WebSocketService;
import com.asteroid.service.ThreatScoringService;
import com.asteroid.dto.ThreatScore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ThreatScoringConsumer {

    private final AsteroidRepository asteroidRepository;
    private final ThreatScoringService scoringService;
    private final WebSocketService webSocketService;

    @KafkaListener(topics = "asteroid-events", groupId = "threat-scorer")
    public void scoreAsteroid(AsteroidEvent event) {
        try {
            Asteroid asteroid = asteroidRepository.findById(event.getAsteroidId())
                    .orElse(null);
            if (asteroid == null)
                return;

            ThreatScore score = scoringService.score(asteroid);

            asteroid.setRiskScore(score.getScore());
            asteroid.setRiskLevel(score.getRiskLevel());
            asteroidRepository.save(asteroid);

            // Send to org-scoped WebSocket topic
            UUID orgId = event.getOrganizationId();
            if (orgId != null) {
                webSocketService.sendThreatScore(orgId, score);
            }

            log.info("Scored asteroid {} => {}/{}", asteroid.getName(),
                    score.getScore(), score.getRiskLevel());
        } catch (Exception e) {
            log.error("Error scoring asteroid: {}", e.getMessage());
        }
    }
}
