package com.asteroid.config;

import com.asteroid.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketAuthInterceptorTest {

    private JwtUtil jwtUtil;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private MessageChannel channel;

    private WebSocketAuthInterceptor interceptor;

    private final UUID userId = UUID.randomUUID();
    private final UUID orgId = UUID.fromString("aaaa1111-1111-1111-1111-111111111111");

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret",
                "thisIsAVeryLongSecretKeyForTestingPurposesAtLeast256Bits!!");
        ReflectionTestUtils.setField(jwtUtil, "jwtExpirationMs", 3600000L);
        interceptor = new WebSocketAuthInterceptor(jwtUtil, userDetailsService);
    }

    @Test
    @DisplayName("STOMP CONNECT with valid JWT authenticates the session")
    void connect_withValidJwt_setsUserOnAccessor() {
        String token = jwtUtil.generateToken(userId, "user@test.com", "ANALYST", orgId);
        UserDetails userDetails = new User("user@test.com", "", Collections.emptyList());
        when(userDetailsService.loadUserByUsername(anyString())).thenReturn(userDetails);

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.addNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);

        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(message, channel);

        assertNotNull(result);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
        assertNotNull(resultAccessor.getUser(), "User should be set on the accessor after auth");
    }

    @Test
    @DisplayName("STOMP CONNECT with invalid JWT throws AccessDeniedException")
    void connect_withInvalidJwt_throwsAccessDenied() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.addNativeHeader("Authorization", "Bearer totally.invalid.token");
        accessor.setLeaveMutable(true);

        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(message, channel));
    }

    @Test
    @DisplayName("STOMP CONNECT with missing Authorization header throws AccessDeniedException")
    void connect_withMissingAuthHeader_throwsAccessDenied() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);

        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(message, channel));
    }

    @Test
    @DisplayName("STOMP SUBSCRIBE to own org topic is allowed")
    void subscribe_toOwnOrgTopic_isAllowed() {
        String token = jwtUtil.generateToken(userId, "user@test.com", "ANALYST", orgId);
        UserDetails userDetails = new User("user@test.com", "", Collections.emptyList());

        // Simulate an authenticated SUBSCRIBE (user already set via CONNECT)
        StompHeaderAccessor subscribeAccessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subscribeAccessor.setDestination("/topic/org/" + orgId + "/alerts");
        subscribeAccessor.setLeaveMutable(true);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userDetails, null, Collections.emptyList());
        auth.setDetails(orgId);
        subscribeAccessor.setUser(auth);

        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], subscribeAccessor.getMessageHeaders());

        assertDoesNotThrow(() -> interceptor.preSend(message, channel));
    }

    @Test
    @DisplayName("STOMP SUBSCRIBE to a different org topic throws AccessDeniedException (cross-tenant blocked)")
    void subscribe_toDifferentOrgTopic_throwsAccessDenied() {
        UUID attackerOrgId = UUID.fromString("dddd4444-4444-4444-4444-444444444444");
        UUID victimOrgId = UUID.fromString("aaaa1111-1111-1111-1111-111111111111");

        UserDetails userDetails = new User("attacker@test.com", "", Collections.emptyList());
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userDetails, null, Collections.emptyList());
        auth.setDetails(attackerOrgId); // Attacker's org

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/topic/org/" + victimOrgId + "/alerts"); // Victim's topic
        accessor.setUser(auth);
        accessor.setLeaveMutable(true);

        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(message, channel));
    }
}
