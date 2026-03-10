package com.asteroid.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret",
                "thisIsAVeryLongSecretKeyForTestingPurposesAtLeast256Bits!!");
        ReflectionTestUtils.setField(jwtUtil, "jwtExpirationMs", 3600000L);
    }

    @Test
    void generateToken_shouldContainCorrectClaims() {
        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        String token = jwtUtil.generateToken(userId, "test@example.com", "ADMIN", orgId);

        Claims claims = jwtUtil.parseToken(token);
        assertEquals(userId.toString(), claims.getSubject());
        assertEquals("test@example.com", claims.get("email", String.class));
        assertEquals("ADMIN", claims.get("role", String.class));
        assertEquals(orgId.toString(), claims.get("organizationId", String.class));
    }

    @Test
    void validateToken_shouldReturnTrueForValidToken() {
        String token = jwtUtil.generateToken(UUID.randomUUID(), "test@example.com",
                "OBSERVER", UUID.randomUUID());
        assertTrue(jwtUtil.validateToken(token));
    }

    @Test
    void validateToken_shouldReturnFalseForInvalidToken() {
        assertFalse(jwtUtil.validateToken("invalid.token.here"));
    }

    @Test
    void getUserId_shouldReturnCorrectId() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateToken(userId, "test@example.com", "ADMIN", UUID.randomUUID());
        assertEquals(userId, jwtUtil.getUserId(token));
    }

    @Test
    void getRole_shouldReturnCorrectRole() {
        String token = jwtUtil.generateToken(UUID.randomUUID(), "test@example.com",
                "ADMIN", UUID.randomUUID());
        assertEquals("ADMIN", jwtUtil.getRole(token));
    }

    @Test
    void getOrganizationId_shouldReturnCorrectOrgId() {
        UUID orgId = UUID.randomUUID();
        String token = jwtUtil.generateToken(UUID.randomUUID(), "test@example.com",
                "ADMIN", orgId);
        assertEquals(orgId, jwtUtil.getOrganizationId(token));
    }

    @Test
    void validateTokenWithUsername_shouldReturnTrueForMatchingUser() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateToken(userId, "user@test.com", "ADMIN", UUID.randomUUID());
        assertTrue(jwtUtil.validateToken(token, "user@test.com"),
                "Should return true for a valid token with the matching username");
    }

    @Test
    void validateTokenWithUsername_shouldReturnFalseForWrongUsername() {
        String token = jwtUtil.generateToken(UUID.randomUUID(), "user@test.com", "ADMIN", UUID.randomUUID());
        assertFalse(jwtUtil.validateToken(token, "other@test.com"),
                "Should return false when username does not match token");
    }
}
