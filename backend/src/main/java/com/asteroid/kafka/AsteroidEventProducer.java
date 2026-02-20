package com.asteroid.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsteroidEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendAsteroidEvent(AsteroidEvent event) {
        String key = event.getOrganizationId() != null ? event.getOrganizationId().toString() : "global";
        kafkaTemplate.send("asteroid-events", key, event);
        log.debug("Published asteroid event for org {}: {}", key, event.getName());
    }

    public void sendPositionUpdate(AsteroidPositionEvent event) {
        String key = event.getOrganizationId() != null ? event.getOrganizationId().toString() : "global";
        kafkaTemplate.send("asteroid-position-updates", key, event);
    }
}
