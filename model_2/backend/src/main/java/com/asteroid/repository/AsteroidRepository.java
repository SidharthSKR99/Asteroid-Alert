package com.asteroid.repository;

import com.asteroid.model.Asteroid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AsteroidRepository extends JpaRepository<Asteroid, UUID> {

    // Global queries (for scheduler / internal use)
    List<Asteroid> findByIsPotentiallyHazardousTrue();

    Optional<Asteroid> findByNeoReferenceId(String neoReferenceId);

    long countByIsPotentiallyHazardousTrue();

    Page<Asteroid> findAll(Pageable pageable);

    // Org-scoped queries (for user-facing API)
    Page<Asteroid> findByOrganizationId(UUID organizationId, Pageable pageable);

    List<Asteroid> findByOrganizationId(UUID organizationId);

    List<Asteroid> findByOrganizationIdAndIsPotentiallyHazardousTrue(UUID organizationId);

    long countByOrganizationId(UUID organizationId);

    long countByOrganizationIdAndIsPotentiallyHazardousTrue(UUID organizationId);

    Optional<Asteroid> findByOrganizationIdAndNeoReferenceId(UUID organizationId, String neoReferenceId);
}
