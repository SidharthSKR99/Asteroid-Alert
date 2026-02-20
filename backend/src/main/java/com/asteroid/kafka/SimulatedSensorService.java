package com.asteroid.kafka;

import com.asteroid.model.Asteroid;
import com.asteroid.model.Organization;
import com.asteroid.repository.AsteroidRepository;
import com.asteroid.repository.OrganizationRepository;
import com.asteroid.websocket.WebSocketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class SimulatedSensorService {

        private final AsteroidRepository asteroidRepository;
        private final AsteroidEventProducer eventProducer;
        private final OrganizationRepository organizationRepository;
        private final WebSocketService webSocketService;
        private final Random random = new Random();

        @Scheduled(fixedRateString = "${app.sensor.interval-ms:10000}")
        public void simulateSensorData() {
                List<Organization> orgs = organizationRepository.findByIsActiveTrue();

                for (Organization org : orgs) {
                        List<Asteroid> hazardous = asteroidRepository
                                        .findByOrganizationIdAndIsPotentiallyHazardousTrue(org.getId());

                        if (hazardous.isEmpty())
                                continue;

                        // Pick a random hazardous asteroid for this org
                        Asteroid asteroid = hazardous.get(random.nextInt(hazardous.size()));

                        AsteroidPositionEvent positionEvent = new AsteroidPositionEvent();
                        positionEvent.setAsteroidId(asteroid.getId());
                        positionEvent.setName(asteroid.getName());
                        positionEvent.setCurrentDistanceKm(
                                        asteroid.getMissDistanceKm() != null
                                                        ? asteroid.getMissDistanceKm()
                                                                        .multiply(BigDecimal.valueOf(0.8
                                                                                        + random.nextDouble() * 0.4))
                                                                        .setScale(2, RoundingMode.HALF_UP)
                                                        : BigDecimal.valueOf(1000000));
                        positionEvent.setVelocityKph(
                                        asteroid.getRelativeVelocityKph() != null
                                                        ? asteroid.getRelativeVelocityKph()
                                                                        .multiply(BigDecimal.valueOf(0.9
                                                                                        + random.nextDouble() * 0.2))
                                                                        .setScale(2, RoundingMode.HALF_UP)
                                                        : BigDecimal.valueOf(50000));
                        positionEvent.setApproachAngleDeg(
                                        BigDecimal.valueOf(random.nextDouble() * 360).setScale(2,
                                                        RoundingMode.HALF_UP));
                        positionEvent.setTimestamp(LocalDateTime.now());
                        positionEvent.setOrganizationId(org.getId());

                        eventProducer.sendPositionUpdate(positionEvent);

                        // Also send directly to org-scoped WebSocket
                        webSocketService.sendPositionUpdate(org.getId(), positionEvent);
                }
        }
}
