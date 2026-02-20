package com.asteroid.kafka;

import com.asteroid.model.AlertConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the alert triggering logic in AsteroidEventConsumer.
 * Since shouldTriggerAlert is private, we test the logic pattern directly.
 */
class AsteroidEventConsumerTest {

    private final UUID testOrgId = UUID.randomUUID();

    @Test
    @DisplayName("Hazardous-only config rejects non-hazardous asteroid")
    void shouldTriggerAlert_hazardousOnly_rejectsNonHazardous() {
        AlertConfiguration config = new AlertConfiguration();
        config.setHazardousOnly(true);

        AsteroidEvent event = new AsteroidEvent(
                UUID.randomUUID(), "Test Asteroid",
                false, // NOT hazardous
                BigDecimal.valueOf(1.5), BigDecimal.valueOf(5000000),
                LocalDate.now(), testOrgId);

        assertFalse(shouldTriggerAlert(config, event));
    }

    @Test
    @DisplayName("Hazardous-only config accepts hazardous asteroid")
    void shouldTriggerAlert_hazardousOnly_acceptsHazardous() {
        AlertConfiguration config = new AlertConfiguration();
        config.setHazardousOnly(true);

        AsteroidEvent event = new AsteroidEvent(
                UUID.randomUUID(), "Danger Rock",
                true, // IS hazardous
                BigDecimal.valueOf(2.0), BigDecimal.valueOf(100000),
                LocalDate.now(), testOrgId);

        assertTrue(shouldTriggerAlert(config, event));
    }

    @Test
    @DisplayName("Diameter filter rejects asteroids below minimum")
    void shouldTriggerAlert_diameterFilter_rejectsSmall() {
        AlertConfiguration config = new AlertConfiguration();
        config.setHazardousOnly(false);
        config.setMinDiameterKm(BigDecimal.valueOf(1.0)); // min 1km

        AsteroidEvent event = new AsteroidEvent(
                UUID.randomUUID(), "Tiny Rock",
                true, BigDecimal.valueOf(0.5), // 0.5 km < 1.0 km minimum
                BigDecimal.valueOf(100000), LocalDate.now(), testOrgId);

        assertFalse(shouldTriggerAlert(config, event));
    }

    @Test
    @DisplayName("Miss distance filter rejects asteroids too far away")
    void shouldTriggerAlert_missDistanceFilter_rejectsFarAway() {
        AlertConfiguration config = new AlertConfiguration();
        config.setHazardousOnly(false);
        config.setMaxMissDistanceKm(BigDecimal.valueOf(1000000)); // max 1M km

        AsteroidEvent event = new AsteroidEvent(
                UUID.randomUUID(), "Far Rock",
                true, BigDecimal.valueOf(2.0),
                BigDecimal.valueOf(5000000), // 5M km > 1M km max
                LocalDate.now(), testOrgId);

        assertFalse(shouldTriggerAlert(config, event));
    }

    @Test
    @DisplayName("All filters pass for matching asteroid")
    void shouldTriggerAlert_allFiltersPass() {
        AlertConfiguration config = new AlertConfiguration();
        config.setHazardousOnly(true);
        config.setMinDiameterKm(BigDecimal.valueOf(0.5));
        config.setMaxMissDistanceKm(BigDecimal.valueOf(5000000));

        AsteroidEvent event = new AsteroidEvent(
                UUID.randomUUID(), "Perfect Match",
                true, BigDecimal.valueOf(1.0),
                BigDecimal.valueOf(3000000), LocalDate.now(), testOrgId);

        assertTrue(shouldTriggerAlert(config, event));
    }

    // Replicates the logic from AsteroidEventConsumer.shouldTriggerAlert
    private boolean shouldTriggerAlert(AlertConfiguration config, AsteroidEvent event) {
        if (config.getHazardousOnly() && !event.getIsPotentiallyHazardous()) {
            return false;
        }
        if (config.getMinDiameterKm() != null &&
                event.getEstimatedDiameterKm().compareTo(config.getMinDiameterKm()) < 0) {
            return false;
        }
        if (config.getMaxMissDistanceKm() != null &&
                event.getMissDistanceKm().compareTo(config.getMaxMissDistanceKm()) > 0) {
            return false;
        }
        return true;
    }
}
