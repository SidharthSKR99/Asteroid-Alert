package com.asteroid.controller;

import com.asteroid.kafka.AnalyticsConsumer;
import com.asteroid.service.AlertService;
import com.asteroid.service.AsteroidService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final AsteroidService asteroidService;
    private final AlertService alertService;
    private final AnalyticsConsumer analyticsConsumer;

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats(Authentication auth) {
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(Map.of(
                "totalAsteroids", asteroidService.countByOrganization(orgId),
                "hazardousCount", asteroidService.countHazardousByOrganization(orgId),
                "activeAlerts", alertService.countActiveAlertsByOrg(orgId),
                "configurations", alertService.getActiveConfigurationsByOrg(orgId).size(),
                "closestApproachKm", analyticsConsumer.getClosestApproach(),
                "maxVelocityKph", analyticsConsumer.getMaxVelocity(),
                "totalPositionUpdates", analyticsConsumer.getTotalUpdatesProcessed()));
    }
}
