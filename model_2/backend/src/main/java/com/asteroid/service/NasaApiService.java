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
    private final ThreatScoringService scoringService;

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

        log.info("Fetching asteroids from NASA API");
        System.out.println("NASA-SYNC: Starting fetch from " + url);

        try {
            JsonNode response = webClientBuilder.build()
                    .get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block(java.time.Duration.ofSeconds(60)); // Timeout after 60s

            if (response != null) {
                System.out.println("NASA-SYNC: Response received. Processing...");
                // Fetch data for all active organizations
                List<Organization> orgs = organizationRepository.findByIsActiveTrue();
                for (Organization org : orgs) {
                    processNasaResponse(response, org);
                }
                System.out.println("NASA-SYNC: Completed successfully.");
            }
        } catch (Exception e) {
            log.error("Failed to fetch asteroids from NASA: {}", e.getMessage());
            System.err.println("NASA-SYNC FAILED: " + e.getMessage());
            e.printStackTrace();
        }
    }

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
        asteroid.setAbsoluteMagnitudeH(new BigDecimal(neo.get("absolute_magnitude_h").asText()));
        asteroid.setIsPotentiallyHazardous(neo.get("is_potentially_hazardous_asteroid").asBoolean());
        asteroid.setIsSentryObject(neo.get("is_sentry_object").asBoolean());

        JsonNode diameter = neo.get("estimated_diameter").get("kilometers");
        asteroid.setEstimatedDiameterMinKm(new BigDecimal(diameter.get("estimated_diameter_min").asText()));
        asteroid.setEstimatedDiameterMaxKm(new BigDecimal(diameter.get("estimated_diameter_max").asText()));

        JsonNode closeApproach = neo.get("close_approach_data").get(0);
        asteroid.setCloseApproachDate(LocalDate.parse(closeApproach.get("close_approach_date").asText()));
        asteroid.setRelativeVelocityKph(new BigDecimal(
                closeApproach.get("relative_velocity").get("kilometers_per_hour").asText()));
        asteroid.setMissDistanceKm(new BigDecimal(
                closeApproach.get("miss_distance").get("kilometers").asText()));
        asteroid.setOrbitingBody(closeApproach.get("orbiting_body").asText());

        if (asteroid.getCreatedAt() == null) {
            asteroid.setCreatedAt(LocalDateTime.now());
        }
        asteroid.setUpdatedAt(LocalDateTime.now());

        // Calculate Threat Score (Physics-based)
        try {
            com.asteroid.dto.ThreatScore score = scoringService.score(asteroid);
            asteroid.setRiskScore(score.getScore());
            asteroid.setRiskLevel(score.getRiskLevel());
        } catch (Exception e) {
            log.warn("Failed to calculate risk score for {}: {}", asteroid.getName(), e.getMessage());
            // Default to MINIMAL if scoring fails
            if (asteroid.getRiskScore() == null) {
                asteroid.setRiskScore(0);
                asteroid.setRiskLevel("MINIMAL");
            }
        }
    }
}
