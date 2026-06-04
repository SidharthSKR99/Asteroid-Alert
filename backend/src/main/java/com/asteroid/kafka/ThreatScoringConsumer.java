package com.asteroid.kafka;

import com.asteroid.model.Asteroid;
import com.asteroid.repository.AsteroidRepository;
import com.asteroid.websocket.WebSocketService;
import com.asteroid.service.ThreatScoringService;
import com.asteroid.dto.ThreatScore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ThreatScoringConsumer {

    private final AsteroidRepository asteroidRepository;
    private final ThreatScoringService scoringService;
    private final WebSocketService webSocketService;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 2.0),
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            dltTopicSuffix = "-dlt"
    )
    @KafkaListener(topics = "asteroid-events", groupId = "threat-scorer")
    public void scoreAsteroid(AsteroidEvent event) {
        Asteroid asteroid = asteroidRepository.findById(event.getAsteroidId())
                .orElse(null);
        if (asteroid == null) {
            log.warn("Asteroid not found for scoring: {}", event.getAsteroidId());
            return; // Not retryable — asteroid genuinely doesn't exist
        }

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
    }

    @DltHandler
    public void handleDlt(AsteroidEvent event, @Header("kafka_receivedTopic") String topic) {
        log.error("DLT [threat-scorer]: event for '{}' failed all retries. Dead-lettered from topic: {}",
                event != null ? event.getName() : "unknown", topic);
    }
}
