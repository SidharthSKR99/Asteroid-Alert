package com.asteroid.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Second Kafka consumer (different consumer group) — demonstrates fan-out
 * pattern.
 * Processes "position-updates" independently for real-time analytics.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsConsumer {

    private BigDecimal closestApproach = BigDecimal.ZERO;
    private BigDecimal maxVelocity = BigDecimal.ZERO;
    private final AtomicLong totalPositionUpdates = new AtomicLong(0);

    @KafkaListener(topics = "asteroid-position-updates", groupId = "analytics-processor")
    public void processPositionUpdate(AsteroidPositionEvent event) {
        totalPositionUpdates.incrementAndGet();

        if (closestApproach.equals(BigDecimal.ZERO) ||
                event.getCurrentDistanceKm().compareTo(closestApproach) < 0) {
            closestApproach = event.getCurrentDistanceKm();
        }

        if (event.getVelocityKph().compareTo(maxVelocity) > 0) {
            maxVelocity = event.getVelocityKph();
        }

        if (totalPositionUpdates.get() % 100 == 0) {
            log.info("Analytics: {} position updates processed. Closest approach: {} km",
                    totalPositionUpdates.get(),
                    closestApproach.setScale(0, RoundingMode.HALF_UP));
        }
    }

    public BigDecimal getClosestApproach() {
        return closestApproach;
    }

    public BigDecimal getMaxVelocity() {
        return maxVelocity;
    }

    public long getTotalUpdatesProcessed() {
        return totalPositionUpdates.get();
    }
}
