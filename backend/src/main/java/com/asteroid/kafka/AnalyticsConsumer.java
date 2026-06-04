package com.asteroid.kafka;

import com.asteroid.model.AnalyticsSnapshot;
import com.asteroid.repository.AnalyticsSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Second Kafka consumer (different consumer group) — demonstrates fan-out pattern.
 * Processes "position-updates" independently for real-time analytics.
 *
 * Analytics state is now persisted to Postgres (analytics_snapshots table)
 * instead of in-memory fields, making it safe for horizontal scaling.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsConsumer {

    private final AnalyticsSnapshotRepository snapshotRepo;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 500, multiplier = 2.0),
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            dltTopicSuffix = "-dlt"
    )
    @KafkaListener(topics = "asteroid-position-updates", groupId = "analytics-processor")
    @Transactional
    public void processPositionUpdate(AsteroidPositionEvent event) {
        UUID orgId = event.getOrganizationId();
        if (orgId == null) return;

        // Load or create snapshot for this org
        AnalyticsSnapshot snap = snapshotRepo
                .findTopByOrganizationIdOrderBySnapshotAtDesc(orgId)
                .map(existing -> {
                    // Re-use existing if within last hour (don't create a row per event)
                    if (existing.getSnapshotAt().isAfter(OffsetDateTime.now().minusHours(1))) {
                        return existing;
                    }
                    return new AnalyticsSnapshot();
                })
                .orElse(new AnalyticsSnapshot());

        snap.setOrganizationId(orgId);
        snap.setSnapshotAt(OffsetDateTime.now());
        snap.setTotalUpdates(snap.getTotalUpdates() + 1);

        // Track closest approach
        double newDist = event.getCurrentDistanceKm() != null
                ? event.getCurrentDistanceKm().doubleValue() : 0.0;
        if (snap.getClosestApproachKm() == null || newDist < snap.getClosestApproachKm()) {
            snap.setClosestApproachKm(newDist);
        }

        // Track max velocity
        double newVel = event.getVelocityKph() != null
                ? event.getVelocityKph().doubleValue() : 0.0;
        if (snap.getMaxVelocityKph() == null || newVel > snap.getMaxVelocityKph()) {
            snap.setMaxVelocityKph(newVel);
        }

        snapshotRepo.save(snap);

        if (snap.getTotalUpdates() % 100 == 0) {
            log.info("Analytics [org={}]: {} position updates. Closest approach: {} km",
                    orgId, snap.getTotalUpdates(), snap.getClosestApproachKm());
        }
    }

    @DltHandler
    public void handleDlt(AsteroidPositionEvent event,
                          @Header("kafka_receivedTopic") String topic) {
        log.error("DLT [analytics-processor]: position update failed all retries from topic: {}", topic);
    }
}
