package com.asteroid.config;

import com.asteroid.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(accessor);
        }
        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                String username = jwtUtil.extractUsername(token);
                if (username != null && jwtUtil.validateToken(token, username)) {
                    UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(userDetails,
                            null, userDetails.getAuthorities());
                    // Store extra details (Org ID) for subscription checks
                    auth.setDetails(jwtUtil.getOrganizationId(token));
                    accessor.setUser(auth);
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    log.info("WebSocket connection authenticated for user: {}", username);
                } else {
                    log.warn("Invalid JWT in WebSocket connection attempt");
                    throw new AccessDeniedException("Invalid JWT");
                }
            } catch (Exception e) {
                log.error("WebSocket authentication failed", e);
                throw new AccessDeniedException("Authentication failed");
            }
        } else {
            log.warn("Missing Authorization header in STOMP CONNECT");
            throw new AccessDeniedException("Missing Authorization header");
        }
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        UsernamePasswordAuthenticationToken user = (UsernamePasswordAuthenticationToken) accessor.getUser();

        if (user == null || destination == null) {
            throw new AccessDeniedException("Unauthenticated subscription attempt");
        }

        // Enforce Org Isolation on /topic/org/{orgId}/**
        if (destination.startsWith("/topic/org/")) {
            String[] parts = destination.split("/");
            // Expected format: /topic/org/{orgId}/... (e.g. /topic/org/uuid-123/alerts)
            // parts[0] = ""
            // parts[1] = "topic"
            // parts[2] = "org"
            // parts[3] = {orgId}
            if (parts.length >= 4) {
                String targetOrgId = parts[3];
                String userOrgId = user.getDetails().toString();

                if (!targetOrgId.equals(userOrgId)) {
                    log.warn("Cross-Tenant Subscription Blocked! User Org: {} -> Target Org: {}", userOrgId,
                            targetOrgId);
                    throw new AccessDeniedException("Cross-tenant subscription forbidden");
                }
            }
        }
    }
}
