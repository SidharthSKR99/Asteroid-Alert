package com.asteroid.repository;

import com.asteroid.model.AlertHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AlertHistoryRepository extends JpaRepository<AlertHistory, UUID> {

    // Global queries
    List<AlertHistory> findAllByOrderByCreatedAtDesc();

    List<AlertHistory> findByIsDismissedFalse();

    long countByIsDismissedFalse();

    // Org-scoped queries
    List<AlertHistory> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    List<AlertHistory> findByOrganizationIdAndIsDismissedFalse(UUID organizationId);

    long countByOrganizationIdAndIsDismissedFalse(UUID organizationId);
}
