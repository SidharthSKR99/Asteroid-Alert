package com.asteroid.config;

import com.asteroid.security.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.sql.Types;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TenantInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TenantInterceptor.class);

    private final JwtUtil jwtUtil;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull Object handler) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                // Check if we have a valid org ID in the token
                if (jwtUtil.validateToken(token)) {
                    UUID orgId = jwtUtil.getOrganizationId(token); // throws if not a valid UUID
                    // Pass Org ID to Postgres RLS session variable using a parameterized
                    // Connection callback — avoids SQL injection via crafted JWT claims.
                    jdbcTemplate.execute((java.sql.Connection con) -> {
                        try (var stmt = con.prepareStatement("SET LOCAL app.current_org_id = ?")) {
                            stmt.setObject(1, orgId, Types.OTHER);
                            stmt.execute();
                            return null;
                        }
                    });
                    MDC.put("orgId", orgId.toString());
                }
            } catch (Exception e) {
                // If token is invalid or no org, RLS will block access (default deny if policy active).
                // Don't fail here — public endpoints must still proceed.
                log.debug("TenantInterceptor: could not set org context ({})", e.getMessage());
            }
        }
        return true;
    }

    @Override
    public void postHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull Object handler, ModelAndView modelAndView) {
        MDC.remove("orgId");
    }
}
