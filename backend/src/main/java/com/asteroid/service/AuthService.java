package com.asteroid.service;

import com.asteroid.exception.BadRequestException;
import com.asteroid.exception.ResourceNotFoundException;
import com.asteroid.model.Organization;
import com.asteroid.model.User;
import com.asteroid.model.UserOrganization;
import com.asteroid.repository.OrganizationRepository;
import com.asteroid.repository.RoleRepository;
import com.asteroid.repository.UserOrganizationRepository;
import com.asteroid.repository.UserRepository;
import com.asteroid.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final RoleRepository roleRepository;
    private final UserOrganizationRepository userOrgRepository;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;

    @Transactional
    public String register(String email, String password, String firstName,
            String lastName, String organizationSlug) {
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email already exists");
        }

        Organization org = organizationRepository.findBySlug(organizationSlug)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        var defaultRole = roleRepository.findByName("OBSERVER")
                .orElseThrow(() -> new ResourceNotFoundException("Default role not found"));

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setIsActive(true);
        user.setCreatedAt(LocalDateTime.now());
        user = userRepository.save(user);

        UserOrganization userOrg = new UserOrganization();
        userOrg.setUser(user);
        userOrg.setOrganization(org);
        userOrg.setRole(defaultRole);
        userOrg.setJoinedAt(LocalDateTime.now());
        userOrgRepository.save(userOrg);

        return jwtUtil.generateToken(user.getId(), user.getEmail(),
                defaultRole.getName(), org.getId());
    }

    @Transactional(readOnly = true)
    public String login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BadRequestException("Invalid credentials");
        }

        if (!user.getIsActive()) {
            throw new BadRequestException("Account is disabled");
        }

        // Get user's first organization and role
        var userOrgs = userOrgRepository.findByUserId(user.getId());
        if (userOrgs.isEmpty()) {
            throw new ResourceNotFoundException("User has no organization assignment");
        }

        UserOrganization userOrg = userOrgs.get(0);
        return jwtUtil.generateToken(user.getId(), user.getEmail(),
                userOrg.getRole().getName(), userOrg.getOrganization().getId());
    }

    public User getCurrentUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
