package com.asteroid.controller;

import com.asteroid.dto.ThreatScore;
import com.asteroid.model.Asteroid;
import com.asteroid.service.AsteroidService;
import com.asteroid.service.ThreatScoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/threat")
@RequiredArgsConstructor
public class ThreatController {

        private final AsteroidService asteroidService;
        private final ThreatScoringService scoringService;

        @GetMapping("/scores")
        public ResponseEntity<List<com.asteroid.dto.ThreatScoreSummary>> getAllScores(Authentication auth) {
                UUID orgId = (UUID) auth.getDetails();
                List<Asteroid> asteroids = asteroidService.getAsteroidsByOrganization(orgId);
                List<com.asteroid.dto.ThreatScoreSummary> scored = asteroids.stream()
                                .map(a -> com.asteroid.dto.ThreatScoreSummary.builder()
                                                .id(a.getId())
                                                .name(a.getName())
                                                .neoReferenceId(a.getNeoReferenceId())
                                                .riskScore(a.getRiskScore() != null ? a.getRiskScore() : 0)
                                                .riskLevel(a.getRiskLevel() != null ? a.getRiskLevel() : "MINIMAL")
                                                .isPotentiallyHazardous(a.getIsPotentiallyHazardous())
                                                .estimatedDiameterMaxKm(a.getEstimatedDiameterMaxKm())
                                                .missDistanceKm(a.getMissDistanceKm())
                                                .closeApproachDate(a.getCloseApproachDate() != null
                                                                ? a.getCloseApproachDate().toString()
                                                                : "")
                                                .build())
                                .sorted(java.util.Comparator
                                                .comparingInt(com.asteroid.dto.ThreatScoreSummary::getRiskScore)
                                                .reversed())
                                .toList();

                return ResponseEntity.ok(scored);
        }

        @GetMapping("/score/{asteroidId}")
        public ResponseEntity<ThreatScore> getScore(@PathVariable UUID asteroidId, Authentication auth) {
                Asteroid asteroid = asteroidService.getAsteroidById(asteroidId);
                UUID orgId = (UUID) auth.getDetails();
                if (asteroid.getOrganization() != null && !asteroid.getOrganization().getId().equals(orgId)) {
                        return ResponseEntity.status(403).build();
                }
                return ResponseEntity.ok(scoringService.score(asteroid));
        }
}
