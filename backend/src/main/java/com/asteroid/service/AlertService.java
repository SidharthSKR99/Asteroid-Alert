package com.asteroid.service;

import com.asteroid.exception.ResourceNotFoundException;
import com.asteroid.exception.TenantAccessDeniedException;
import com.asteroid.model.AlertConfiguration;
import com.asteroid.model.AlertHistory;
import com.asteroid.model.User;
import com.asteroid.repository.AlertConfigurationRepository;
import com.asteroid.repository.AlertHistoryRepository;
import com.asteroid.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertConfigurationRepository configRepository;
    private final AlertHistoryRepository historyRepository;
    private final UserRepository userRepository;

    // ---- Global methods ----

    public List<AlertConfiguration> getActiveConfigurations() {
        return configRepository.findByIsActiveTrue();
    }

    public AlertConfiguration createConfiguration(AlertConfiguration config) {
        config.setCreatedAt(LocalDateTime.now());
        return configRepository.save(config);
    }

    public List<AlertHistory> getAlertHistory() {
        return historyRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<AlertHistory> getActiveAlerts() {
        return historyRepository.findByIsDismissedFalse();
    }

    public AlertHistory createAlert(AlertHistory alert) {
        alert.setCreatedAt(LocalDateTime.now());
        return historyRepository.save(alert);
    }

    public AlertHistory dismissAlert(UUID alertId, UUID userId, UUID orgId, String reason) {
        AlertHistory alert = historyRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found"));

        // Tenant isolation: ensure alert belongs to caller's organization
        if (alert.getOrganization() != null && !alert.getOrganization().getId().equals(orgId)) {
            throw new TenantAccessDeniedException("Cannot dismiss alert from another organization");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        alert.setIsDismissed(true);
        alert.setDismissedBy(user);
        alert.setDismissedAt(LocalDateTime.now());
        alert.setDismissReason(reason);

        return historyRepository.save(alert);
    }

    public long countActiveAlerts() {
        return historyRepository.countByIsDismissedFalse();
    }

    // ---- Org-scoped methods ----

    public List<AlertConfiguration> getActiveConfigurationsByOrg(UUID orgId) {
        return configRepository.findByOrganizationIdAndIsActiveTrue(orgId);
    }

    public List<AlertHistory> getAlertHistoryByOrg(UUID orgId) {
        return historyRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId);
    }

    public List<AlertHistory> getActiveAlertsByOrg(UUID orgId) {
        return historyRepository.findByOrganizationIdAndIsDismissedFalse(orgId);
    }

    public long countActiveAlertsByOrg(UUID orgId) {
        return historyRepository.countByOrganizationIdAndIsDismissedFalse(orgId);
    }
}
