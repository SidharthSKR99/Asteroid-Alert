package com.asteroid.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

/**
 * HTTP client for the Python ML microservice.
 * 
 * Calls the FastAPI /predict endpoint to get scikit-learn logistic regression
 * predictions. Falls back gracefully if the ML service is unavailable.
 */
@Slf4j
@Service
public class MlScoringClient {

    private final org.springframework.web.client.RestTemplate restTemplate;
    private final String mlServiceUrl;

    public MlScoringClient(
            org.springframework.boot.web.client.RestTemplateBuilder restTemplateBuilder,
            @Value("${app.ml-service.url:http://localhost:8000}") String mlServiceUrl) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
        this.mlServiceUrl = mlServiceUrl;
    }

    /**
     * Calls Python ML service to get a threat prediction.
     * 
     * @return Map with hazardous_probability, risk_score, risk_level,
     *         feature_contributions
     *         or null if ML service is unavailable
     */
    public Map<String, Object> predict(
            BigDecimal diameterKm,
            BigDecimal missDistanceKm,
            BigDecimal velocityKph,
            BigDecimal magnitudeH,
            boolean isSentryObject) {

        try {
            Map<String, Object> request = Map.of(
                    "estimated_diameter_max_km", doubleVal(diameterKm),
                    "miss_distance_km", doubleVal(missDistanceKm),
                    "relative_velocity_kph", doubleVal(velocityKph),
                    "absolute_magnitude_h", doubleVal(magnitudeH),
                    "is_sentry_object", isSentryObject ? 1 : 0);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(
                    mlServiceUrl + "/predict",
                    request,
                    Map.class);

            log.debug("ML prediction: {}", response);
            return response;
        } catch (Exception e) {
            log.warn("ML service unavailable, falling back to rule-based scoring: {}", e.getMessage());
            return null;
        }
    }

    private double doubleVal(BigDecimal bd) {
        return bd != null ? bd.doubleValue() : 0.0;
    }
}
