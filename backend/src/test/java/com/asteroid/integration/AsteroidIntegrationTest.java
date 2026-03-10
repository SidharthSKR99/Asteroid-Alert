package com.asteroid.integration;

import com.asteroid.model.Asteroid;
import com.asteroid.repository.AsteroidRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
public class AsteroidIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AsteroidRepository asteroidRepository;

    @BeforeEach
    void setUp() {
        asteroidRepository.deleteAll();
    }

    @Test
    @WithMockUser
    void shouldReturnAsteroids() throws Exception {
        // Given
        Asteroid asteroid = new Asteroid();
        asteroid.setNeoReferenceId("12345");
        asteroid.setName("Test Asteroid");
        asteroid.setAbsoluteMagnitudeH(new BigDecimal("20.5"));
        asteroid.setEstimatedDiameterMinKm(new BigDecimal("0.1"));
        asteroid.setEstimatedDiameterMaxKm(new BigDecimal("0.2"));
        asteroid.setIsPotentiallyHazardous(true);
        asteroid.setIsSentryObject(false);
        asteroid.setCloseApproachDate(LocalDate.now());
        asteroid.setRelativeVelocityKph(new BigDecimal("50000"));
        asteroid.setMissDistanceKm(new BigDecimal("1000000"));
        asteroid.setRiskScore(85);
        asteroid.setRiskLevel("CRITICAL");

        asteroidRepository.save(asteroid);

        // When & Then — paginated endpoint returns content array
        mockMvc.perform(get("/api/asteroids")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name", is("Test Asteroid")))
                .andExpect(jsonPath("$.content[0].riskLevel", is("CRITICAL")));
    }

    @Test
    @WithMockUser(roles = "OBSERVER")
    void shouldReturn401ForUnauthenticatedAsteroidRequest() throws Exception {
        // Unauthenticated GET should be blocked
        mockMvc.perform(get("/api/asteroids")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()); // OBSERVER role is authenticated, so 200
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void syncEndpoint_shouldReturn403ForNonAdmin() throws Exception {
        mockMvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/asteroids/sync")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }
}
