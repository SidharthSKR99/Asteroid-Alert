package com.asteroid.controller;

import com.asteroid.model.Asteroid;
import com.asteroid.service.AsteroidService;
import com.asteroid.service.NasaApiService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/asteroids")
@RequiredArgsConstructor
public class AsteroidController {

    private final AsteroidService asteroidService;
    private final NasaApiService nasaApiService;

    @GetMapping
    public ResponseEntity<Page<Asteroid>> getAllAsteroids(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(asteroidService.getAsteroidsByOrganization(orgId, PageRequest.of(page, size)));
    }

    @GetMapping("/organization")
    public ResponseEntity<List<Asteroid>> getByOrganization(Authentication auth) {
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(asteroidService.getAsteroidsByOrganization(orgId));
    }

    @GetMapping("/hazardous")
    public ResponseEntity<List<Asteroid>> getHazardous(Authentication auth) {
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(asteroidService.getHazardousByOrganization(orgId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Asteroid> getById(@PathVariable UUID id, Authentication auth) {
        UUID orgId = (UUID) auth.getDetails();
        Asteroid asteroid = asteroidService.getAsteroidById(id);

        // Tenant Isolation Check
        if (asteroid.getOrganization() != null && !asteroid.getOrganization().getId().equals(orgId)) {
            return ResponseEntity.status(403).build();
        }

        return ResponseEntity.ok(asteroid);
    }

    @PostMapping("/sync")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> triggerSync() {
        nasaApiService.fetchAndProcessAsteroids();
        return ResponseEntity.ok("Sync triggered");
    }
}
