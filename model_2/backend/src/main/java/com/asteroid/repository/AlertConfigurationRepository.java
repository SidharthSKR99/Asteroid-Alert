package com.asteroid.repository;

import com.asteroid.model.AlertConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AlertConfigurationRepository extends JpaRepository<AlertConfiguration, UUID> {

    List<AlertConfiguration> findByIsActiveTrue();

    List<AlertConfiguration> findByOrganizationIdAndIsActiveTrue(UUID organizationId);
}
