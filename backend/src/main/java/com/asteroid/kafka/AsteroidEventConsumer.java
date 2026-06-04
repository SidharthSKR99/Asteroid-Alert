package com.asteroid.kafka;

import com.asteroid.model.AlertConfiguration;
import com.asteroid.model.AlertHistory;
import com.asteroid.model.Organization;
import com.asteroid.repository.AlertConfigurationRepository;
import com.asteroid.repository.AlertHistoryRepository;
import com.asteroid.repository.AsteroidRepository;
import com.asteroid.repository.OrganizationRepository;
import com.asteroid.websocket.WebSocketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsteroidEventConsumer {

    private final AlertConfigurationRepository configRepo;
    private final AlertHistoryRepository alertHistoryRepo;
    private final AsteroidRepository asteroidRepo;
    private final OrganizationRepository orgRepo;
    private final WebSocketService webSocketService;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 2.0),
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            dltTopicSuffix = "-dlt"
    )
    @KafkaListener(topics = "asteroid-events", groupId = "alert-processor")
    public void processAsteroidEvent(AsteroidEvent event) {
        log.info("Processing asteroid event: {} for org {}", event.getName(), event.getOrganizationId());

        UUID orgId = event.getOrganizationId();
        if (orgId == null)
            return;

        // Get org-scoped alert configurations
        List<AlertConfiguration> configs = configRepo.findByOrganizationIdAndIsActiveTrue(orgId);

        for (AlertConfiguration config : configs) {
            if (shouldTriggerAlert(event, config)) {
                AlertHistory alert = new AlertHistory();

                // Set organization
                Organization org = orgRepo.findById(orgId).orElse(null);
                if (org == null) {
                    log.warn("Organization {} not found, skipping alert for {}", orgId, event.getName());
                    continue;
                }
                alert.setOrganization(org);
                alert.setConfiguration(config);
                alert.setSeverity(config.getSeverity());
                alert.setTitle(String.format("Alert: %s", event.getName()));
                alert.setMessage(formatAlertMessage(event, config));
                alert.setIsDismissed(false);
                alert.setCreatedAt(LocalDateTime.now());

                // Link to asteroid if exists
                asteroidRepo.findById(event.getAsteroidId()).ifPresent(alert::setAsteroid);

                alertHistoryRepo.save(alert);

                // Send to org-scoped WebSocket topic
                webSocketService.sendAlert(orgId, alert);
                log.info("Alert triggered for org {} - {}", orgId, alert.getTitle());
            }
        }
    }

    private boolean shouldTriggerAlert(AsteroidEvent event, AlertConfiguration config) {
        if (config.getHazardousOnly() && !Boolean.TRUE.equals(event.getIsPotentiallyHazardous())) {
            return false;
        }
        if (config.getMinDiameterKm() != null && event.getEstimatedDiameterKm() != null
                && event.getEstimatedDiameterKm().compareTo(config.getMinDiameterKm()) < 0) {
            return false;
        }
        if (config.getMaxMissDistanceKm() != null && event.getMissDistanceKm() != null
                && event.getMissDistanceKm().compareTo(config.getMaxMissDistanceKm()) > 0) {
            return false;
        }
        return true;
    }

    private String formatAlertMessage(AsteroidEvent event, AlertConfiguration config) {
        return String.format(
                "Near-Earth Object '%s' detected. Hazardous: %s, Distance: %s km, Diameter: ~%s km. Config: %s",
                event.getName(),
                event.getIsPotentiallyHazardous(),
                event.getMissDistanceKm(),
                event.getEstimatedDiameterKm(),
                config.getName());
    }
    @DltHandler
    public void handleDlt(AsteroidEvent event, @Header("kafka_receivedTopic") String topic) {
        log.error("DLT [alert-processor]: event for '{}' failed all retries. Dead-lettered from topic: {}",
                event != null ? event.getName() : "unknown", topic);
        // Production: persist to failed_events table, alert ops team
    }
}
