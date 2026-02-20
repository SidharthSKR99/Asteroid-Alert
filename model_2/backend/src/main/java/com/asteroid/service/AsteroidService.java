package com.asteroid.service;

import com.asteroid.model.Asteroid;
import com.asteroid.repository.AsteroidRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AsteroidService {

    private final AsteroidRepository asteroidRepository;

    // ---- Global methods (for scheduler/internal use) ----

    public Page<Asteroid> getAllAsteroids(Pageable pageable) {
        return asteroidRepository.findAll(pageable);
    }

    public List<Asteroid> getAllAsteroidsList() {
        return asteroidRepository.findAll();
    }

    public List<Asteroid> getHazardousAsteroids() {
        return asteroidRepository.findByIsPotentiallyHazardousTrue();
    }

    public Asteroid getAsteroidById(UUID id) {
        return asteroidRepository.findById(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Asteroid not found"));
    }

    public Asteroid saveAsteroid(Asteroid asteroid) {
        return asteroidRepository.save(asteroid);
    }

    public long countAsteroids() {
        return asteroidRepository.count();
    }

    public long countHazardousAsteroids() {
        return asteroidRepository.countByIsPotentiallyHazardousTrue();
    }

    // ---- Org-scoped methods (for user-facing API) ----

    public Page<Asteroid> getAsteroidsByOrganization(UUID orgId, Pageable pageable) {
        return asteroidRepository.findByOrganizationId(orgId, pageable);
    }

    public List<Asteroid> getAsteroidsByOrganization(UUID orgId) {
        return asteroidRepository.findByOrganizationId(orgId);
    }

    public List<Asteroid> getHazardousByOrganization(UUID orgId) {
        return asteroidRepository.findByOrganizationIdAndIsPotentiallyHazardousTrue(orgId);
    }

    public long countByOrganization(UUID orgId) {
        return asteroidRepository.countByOrganizationId(orgId);
    }

    public long countHazardousByOrganization(UUID orgId) {
        return asteroidRepository.countByOrganizationIdAndIsPotentiallyHazardousTrue(orgId);
    }
}
