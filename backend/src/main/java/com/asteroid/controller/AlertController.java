package com.asteroid.controller;

import com.asteroid.model.AlertConfiguration;
import com.asteroid.model.AlertHistory;
import com.asteroid.model.Organization;
import com.asteroid.model.User;
import com.asteroid.repository.OrganizationRepository;
import com.asteroid.repository.UserRepository;
import com.asteroid.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;

    @GetMapping("/configurations")
    public ResponseEntity<List<AlertConfiguration>> getConfigurations(Authentication auth) {
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(alertService.getActiveConfigurationsByOrg(orgId));
    }

    @PostMapping("/configurations")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public ResponseEntity<AlertConfiguration> createConfiguration(
            @RequestBody AlertConfigRequest request,
            Authentication auth) {

        UUID userId = (UUID) auth.getPrincipal();
        UUID orgId = (UUID) auth.getDetails();
        User user = userRepository.findById(userId).orElseThrow();
        Organization org = organizationRepository.findById(orgId).orElseThrow();

        AlertConfiguration config = new AlertConfiguration();
        config.setOrganization(org);
        config.setName(request.name());
        config.setHazardousOnly(request.hazardousOnly());
        config.setMinDiameterKm(request.minDiameterKm());
        config.setMaxMissDistanceKm(request.maxMissDistanceKm());
        config.setSeverity(request.severity());
        config.setIsActive(true);
        config.setCreatedBy(user);

        return ResponseEntity.ok(alertService.createConfiguration(config));
    }

    @GetMapping("/history")
    public ResponseEntity<List<AlertHistory>> getHistory(Authentication auth) {
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(alertService.getAlertHistoryByOrg(orgId));
    }

    @GetMapping("/active")
    public ResponseEntity<List<AlertHistory>> getActiveAlerts(Authentication auth) {
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(alertService.getActiveAlertsByOrg(orgId));
    }

    @PostMapping("/{id}/dismiss")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<AlertHistory> dismissAlert(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        UUID userId = (UUID) auth.getPrincipal();
        UUID orgId = (UUID) auth.getDetails();
        return ResponseEntity.ok(alertService.dismissAlert(id, userId, orgId, body.get("reason")));
    }

    public record AlertConfigRequest(String name, Boolean hazardousOnly,
            java.math.BigDecimal minDiameterKm,
            java.math.BigDecimal maxMissDistanceKm,
            String severity) {
    }
}
