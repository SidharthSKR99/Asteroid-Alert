package com.asteroid.service;

import com.asteroid.exception.BadRequestException;
import com.asteroid.model.*;
import com.asteroid.repository.*;
import com.asteroid.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserOrganizationRepository userOrgRepository;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_shouldCreateUserAndReturnToken() {
        Organization org = new Organization();
        org.setId(UUID.randomUUID());
        org.setSlug("demo-org");

        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setName("OBSERVER");

        when(userRepository.existsByEmail("test@test.com")).thenReturn(false);
        when(organizationRepository.findBySlug("demo-org")).thenReturn(Optional.of(org));
        when(roleRepository.findByName("OBSERVER")).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("pass123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(jwtUtil.generateToken(any(UUID.class), eq("test@test.com"),
                eq("OBSERVER"), any(UUID.class))).thenReturn("mock-token");

        String token = authService.register("test@test.com", "pass123", "Test",
                "User", "demo-org");

        assertEquals("mock-token", token);
        verify(userRepository).save(any(User.class));
        verify(userOrgRepository).save(any(UserOrganization.class));
    }

    @Test
    void register_shouldThrowWhenEmailExists() {
        when(userRepository.existsByEmail("test@test.com")).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> authService.register("test@test.com", "pass123", "Test",
                        "User", "demo-org"));
    }

    @Test
    void login_shouldReturnTokenForValidCredentials() {
        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setEmail("test@test.com");
        user.setPasswordHash("$2a$10$hashed");
        user.setIsActive(true);

        Organization org = new Organization();
        org.setId(orgId);

        Role role = new Role();
        role.setName("OBSERVER");

        UserOrganization userOrg = new UserOrganization();
        userOrg.setOrganization(org);
        userOrg.setRole(role);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("pass123", "$2a$10$hashed")).thenReturn(true);
        when(userOrgRepository.findByUserId(userId)).thenReturn(List.of(userOrg));
        when(jwtUtil.generateToken(userId, "test@test.com", "OBSERVER", orgId))
                .thenReturn("mock-token");

        String token = authService.login("test@test.com", "pass123");

        assertEquals("mock-token", token);
    }

    @Test
    void login_shouldThrowForInvalidPassword() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("test@test.com");
        user.setPasswordHash("$2a$10$hashed");
        user.setIsActive(true);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpass", "$2a$10$hashed")).thenReturn(false);

        assertThrows(BadRequestException.class,
                () -> authService.login("test@test.com", "wrongpass"));
    }

    @Test
    void login_shouldThrowForDisabledAccount() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("test@test.com");
        user.setPasswordHash("$2a$10$hashed");
        user.setIsActive(false);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("pass123", "$2a$10$hashed")).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> authService.login("test@test.com", "pass123"));
    }
}
