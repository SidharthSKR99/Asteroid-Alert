package com.asteroid.controller;

import com.asteroid.model.AlertConfiguration;
import com.asteroid.model.AlertHistory;
import com.asteroid.model.Organization;
import com.asteroid.model.User;
import com.asteroid.repository.OrganizationRepository;
import com.asteroid.repository.UserRepository;
import com.asteroid.service.AlertService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AlertController.class)
class AlertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AlertService alertService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private OrganizationRepository organizationRepository;

    private final UUID orgId = UUID.fromString("aaaa1111-1111-1111-1111-111111111111");
    private final UUID userId = UUID.fromString("cccc1111-1111-1111-1111-111111111111");

    @Test
    @DisplayName("GET /api/alerts/configurations returns 200 for authenticated user")
    @WithMockUser(roles = "ANALYST")
    void getConfigurations_returnsOk() throws Exception {
        AlertConfiguration config = new AlertConfiguration();
        config.setId(UUID.randomUUID());
        config.setName("Test Config");
        config.setHazardousOnly(true);

        when(alertService.getActiveConfigurationsByOrg(any())).thenReturn(List.of(config));

        mockMvc.perform(get("/api/alerts/configurations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Test Config"));
    }

    @Test
    @DisplayName("GET /api/alerts/configurations returns 401 for unauthenticated request")
    void getConfigurations_returns401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/alerts/configurations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/alerts/active returns active (non-dismissed) alerts")
    @WithMockUser(roles = "ANALYST")
    void getActiveAlerts_returnsNonDismissed() throws Exception {
        AlertHistory alert = new AlertHistory();
        alert.setId(UUID.randomUUID());
        alert.setTitle("Hazardous Approach");
        alert.setSeverity("HIGH");
        alert.setIsDismissed(false);
        alert.setCreatedAt(LocalDateTime.now());

        when(alertService.getActiveAlertsByOrg(any())).thenReturn(List.of(alert));

        mockMvc.perform(get("/api/alerts/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Hazardous Approach"))
                .andExpect(jsonPath("$[0].dismissed").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/alerts/configurations returns 403 for OBSERVER role")
    @WithMockUser(roles = "OBSERVER")
    void createConfiguration_returns403ForObserver() throws Exception {
        var body = new AlertController.AlertConfigRequest(
                "My Rule", true, null, null, "MEDIUM");

        mockMvc.perform(post("/api/alerts/configurations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/alerts/{id}/dismiss returns 403 for ANALYST role")
    @WithMockUser(roles = "ANALYST")
    void dismissAlert_returns403ForAnalyst() throws Exception {
        mockMvc.perform(post("/api/alerts/" + UUID.randomUUID() + "/dismiss")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"false alarm\"}"))
                .andExpect(status().isForbidden());
    }
}
