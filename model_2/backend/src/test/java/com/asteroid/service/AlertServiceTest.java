package com.asteroid.service;

import com.asteroid.model.AlertConfiguration;
import com.asteroid.model.AlertHistory;
import com.asteroid.repository.AlertConfigurationRepository;
import com.asteroid.repository.AlertHistoryRepository;
import com.asteroid.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertConfigurationRepository configRepository;
    @Mock
    private AlertHistoryRepository historyRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AlertService alertService;

    @Test
    @DisplayName("countActiveAlerts uses efficient count query")
    void countActiveAlerts_shouldUseCountQuery() {
        when(historyRepository.countByIsDismissedFalse()).thenReturn(5L);

        long count = alertService.countActiveAlerts();

        assertEquals(5L, count);
        verify(historyRepository).countByIsDismissedFalse();
        verify(historyRepository, never()).findByIsDismissedFalse();
    }

    @Test
    @DisplayName("getActiveConfigurations returns only active configs")
    void getActiveConfigurations_returnsActiveOnly() {
        AlertConfiguration config = new AlertConfiguration();
        config.setId(UUID.randomUUID());
        config.setIsActive(true);
        config.setName("Test Config");

        when(configRepository.findByIsActiveTrue())
                .thenReturn(List.of(config));

        List<AlertConfiguration> result = alertService.getActiveConfigurations();

        assertEquals(1, result.size());
        assertEquals("Test Config", result.get(0).getName());
    }

    @Test
    @DisplayName("dismissAlert marks alert as dismissed")
    void dismissAlert_shouldUpdateDismissedState() {
        AlertHistory alert = new AlertHistory();
        alert.setId(UUID.randomUUID());
        alert.setIsDismissed(false);

        when(historyRepository.findById(alert.getId())).thenReturn(Optional.of(alert));
        when(historyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        alertService.dismissAlert(alert.getId(), UUID.randomUUID(), "False positive");

        assertTrue(alert.getIsDismissed());
        assertEquals("False positive", alert.getDismissReason());
        verify(historyRepository).save(alert);
    }
}
