package com.asteroid.service;

import com.asteroid.kafka.AsteroidEvent;
import com.asteroid.kafka.AsteroidEventProducer;
import com.asteroid.model.Asteroid;
import com.asteroid.model.Organization;
import com.asteroid.repository.AsteroidRepository;
import com.asteroid.repository.OrganizationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NasaApiService {

    private final WebClient.Builder webClientBuilder;
    private final AsteroidRepository asteroidRepository;
    private final AsteroidEventProducer eventProducer;
    private final OrganizationRepository organizationRepository;

    @Value("${app.nasa.api-key}")
    private String apiKey;

    @Value("${app.nasa.base-url}")
    private String baseUrl;

    public void fetchAndProcessAsteroids() {
        if ("DEMO_KEY".equals(apiKey)) {
            log.warn("Using NASA DEMO_KEY. Rate limits apply (30 req/hr). Please configure a real API key.");
        }

        LocalDate today = LocalDate.now();
        String startDate = today.format(DateTimeFormatter.ISO_DATE);
        String endDate = today.plusDays(7).format(DateTimeFormatter.ISO_DATE);

        String url = String.format("%s/feed?start_date=%s&end_date=%s&api_key=%s",
                baseUrl, startDate, endDate, apiKey);

        log.info("Fetching asteroids from NASA API: {}", url);

        try {
            JsonNode response = webClientBuilder.build()
                    .get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block(java.time.Duration.ofSeconds(60)); // Timeout after 60s

            if (response != null) {
                log.info("NASA-SYNC: Response received. Processing...");
                // Fetch data for all active organizations
                List<Organization> orgs = organizationRepository.findByIsActiveTrue();
                for (Organization org : orgs) {
                    processNasaResponse(response, org);
                }
                log.info("NASA-SYNC: Completed successfully.");
            }
        } catch (Exception e) {
            log.error("Failed to fetch asteroids from NASA: {}", e.getMessage(), e);
        }
    }

    @Transactional
    private void processNasaResponse(JsonNode response, Organization org) {
        JsonNode nearEarthObjects = response.get("near_earth_objects");
        if (nearEarthObjects == null)
            return;

        nearEarthObjects.fields().forEachRemaining(entry -> {
            entry.getValue().forEach(neo -> {
                try {
                    String neoRefId = neo.get("neo_reference_id").asText();

                    // Upsert: find existing for this org or create new
                    Asteroid asteroid = asteroidRepository
                            .findByOrganizationIdAndNeoReferenceId(org.getId(), neoRefId)
                            .orElse(new Asteroid());

                    boolean isNew = asteroid.getId() == null;
                    populateAsteroidFields(asteroid, neo);
                    asteroid.setOrganization(org);

                    asteroid = asteroidRepository.save(asteroid);

                    // Only publish event for new hazardous asteroids
                    if (isNew && asteroid.getIsPotentiallyHazardous()) {
                        AsteroidEvent event = new AsteroidEvent(
                                asteroid.getId(),
                                asteroid.getName(),
                                asteroid.getIsPotentiallyHazardous(),
                                asteroid.getEstimatedDiameterMaxKm(),
                                asteroid.getMissDistanceKm(),
                                asteroid.getCloseApproachDate(),
                                org.getId());
                        eventProducer.sendAsteroidEvent(event);
                    }
                } catch (Exception e) {
                    log.error("Error processing asteroid: {}", e.getMessage());
                }
            });
        });

        log.info("Processed asteroids for organization: {}", org.getName());
    }

    private void populateAsteroidFields(Asteroid asteroid, JsonNode neo) {
        asteroid.setNeoReferenceId(neo.get("neo_reference_id").asText());
        asteroid.setName(neo.get("name").asText());
        asteroid.setNasaJplUrl(neo.has("nasa_jpl_url") ? neo.get("nasa_jpl_url").asText() : null);

        if (neo.has("absolute_magnitude_h") && !neo.get("absolute_magnitude_h").isNull()) {
            asteroid.setAbsoluteMagnitudeH(new BigDecimal(neo.get("absolute_magnitude_h").asText()));
        }

        if (neo.has("is_potentially_hazardous_asteroid")) {
            asteroid.setIsPotentiallyHazardous(neo.get("is_potentially_hazardous_asteroid").asBoolean());
        }
        if (neo.has("is_sentry_object")) {
            asteroid.setIsSentryObject(neo.get("is_sentry_object").asBoolean());
        }

        // Safely parse estimated diameter
        JsonNode diameterNode = neo.has("estimated_diameter") ? neo.get("estimated_diameter") : null;
        JsonNode kmNode = diameterNode != null && diameterNode.has("kilometers")
                ? diameterNode.get("kilometers") : null;
        if (kmNode != null) {
            if (kmNode.has("estimated_diameter_min")) {
                asteroid.setEstimatedDiameterMinKm(new BigDecimal(kmNode.get("estimated_diameter_min").asText()));
            }
            if (kmNode.has("estimated_diameter_max")) {
                asteroid.setEstimatedDiameterMaxKm(new BigDecimal(kmNode.get("estimated_diameter_max").asText()));
            }
        }

        // Safely parse close approach data
        JsonNode closeApproachArray = neo.has("close_approach_data") ? neo.get("close_approach_data") : null;
        if (closeApproachArray != null && closeApproachArray.isArray() && closeApproachArray.size() > 0) {
            JsonNode closeApproach = closeApproachArray.get(0);

            if (closeApproach.has("close_approach_date")) {
                asteroid.setCloseApproachDate(LocalDate.parse(closeApproach.get("close_approach_date").asText()));
            }
            if (closeApproach.has("close_approach_date_full") && !closeApproach.get("close_approach_date_full").isNull()) {
                try {
                    asteroid.setCloseApproachDateFull(
                            LocalDateTime.parse(closeApproach.get("close_approach_date_full").asText(),
                                    DateTimeFormatter.ofPattern("yyyy-MMM-dd HH:mm")));
                } catch (Exception e) {
                    log.debug("Could not parse close_approach_date_full: {}", e.getMessage());
                }
            }

            if (closeApproach.has("relative_velocity")) {
                JsonNode velNode = closeApproach.get("relative_velocity");
                if (velNode.has("kilometers_per_hour")) {
                    asteroid.setRelativeVelocityKph(new BigDecimal(velNode.get("kilometers_per_hour").asText()));
                }
            }
            if (closeApproach.has("miss_distance")) {
                JsonNode missNode = closeApproach.get("miss_distance");
                if (missNode.has("kilometers")) {
                    asteroid.setMissDistanceKm(new BigDecimal(missNode.get("kilometers").asText()));
                }
            }
            if (closeApproach.has("orbiting_body")) {
                asteroid.setOrbitingBody(closeApproach.get("orbiting_body").asText());
            }
        }

        if (asteroid.getCreatedAt() == null) {
            asteroid.setCreatedAt(LocalDateTime.now());
        }
        asteroid.setUpdatedAt(LocalDateTime.now());

        // Threat scoring is handled asynchronously by ThreatScoringConsumer
        // via Kafka to avoid duplicate scoring race conditions.
        if (asteroid.getRiskScore() == null) {
            asteroid.setRiskScore(0);
            asteroid.setRiskLevel("MINIMAL");
        }
    }
}
