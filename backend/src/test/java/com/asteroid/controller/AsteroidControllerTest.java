package com.asteroid.controller;

import com.asteroid.model.Asteroid;
import com.asteroid.model.Organization;
import com.asteroid.service.AsteroidService;
import com.asteroid.service.NasaApiService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AsteroidController.class)
class AsteroidControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AsteroidService asteroidService;

    @MockBean
    private NasaApiService nasaApiService;

    private final UUID orgId = UUID.fromString("aaaa1111-1111-1111-1111-111111111111");
    private final UUID otherOrgId = UUID.fromString("bbbb2222-2222-2222-2222-222222222222");

    @Test
    @DisplayName("GET /api/asteroids returns 200 with paginated results for authenticated user")
    @WithMockUser(roles = "ANALYST")
    void getAllAsteroids_returnsOk() throws Exception {
        Asteroid a = makeAsteroid(orgId);
        when(asteroidService.getAsteroidsByOrganization(any(UUID.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(a)));

        mockMvc.perform(get("/api/asteroids"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Test Rock"));
    }

    @Test
    @DisplayName("GET /api/asteroids returns 401 without authentication")
    void getAllAsteroids_returns401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/asteroids"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/asteroids/{id} returns 403 when asteroid belongs to a different org")
    @WithMockUser(roles = "ANALYST")
    void getById_returns403ForCrossTenantAccess() throws Exception {
        UUID asteroidId = UUID.randomUUID();
        Organization otherOrg = new Organization();
        otherOrg.setId(otherOrgId);

        Asteroid a = makeAsteroid(otherOrgId);
        a.setId(asteroidId);
        a.setOrganization(otherOrg);

        when(asteroidService.getAsteroidById(asteroidId)).thenReturn(a);

        mockMvc.perform(get("/api/asteroids/" + asteroidId))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/asteroids/sync returns 403 for non-ADMIN users")
    @WithMockUser(roles = "ANALYST")
    void triggerSync_returns403ForAnalyst() throws Exception {
        mockMvc.perform(post("/api/asteroids/sync").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/asteroids/sync returns 200 for ADMIN user")
    @WithMockUser(roles = "ADMIN")
    void triggerSync_returns200ForAdmin() throws Exception {
        mockMvc.perform(post("/api/asteroids/sync").with(csrf()))
                .andExpect(status().isOk());
    }

    private Asteroid makeAsteroid(UUID forOrgId) {
        Asteroid a = new Asteroid();
        a.setId(UUID.randomUUID());
        a.setName("Test Rock");
        a.setNeoReferenceId("12345");
        a.setIsPotentiallyHazardous(false);
        a.setMissDistanceKm(BigDecimal.valueOf(5_000_000));
        a.setRiskScore(10);
        a.setRiskLevel("MINIMAL");
        Organization org = new Organization();
        org.setId(forOrgId);
        a.setOrganization(org);
        return a;
    }
}
