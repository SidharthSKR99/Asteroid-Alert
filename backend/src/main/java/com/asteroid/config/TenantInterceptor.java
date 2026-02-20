package com.asteroid.config;

import com.asteroid.security.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TenantInterceptor implements HandlerInterceptor {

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
                    UUID orgId = jwtUtil.getOrganizationId(token);
                    // Pass Org ID to Postgres RLS session variable
                    // SET LOCAL is transaction-scoped; effective for the duration of this request
                    jdbcTemplate.execute("SET LOCAL app.current_org_id = '" + orgId + "'");
                    MDC.put("orgId", orgId.toString());
                }
            } catch (Exception e) {
                // If token is invalid or no org, RLS will likely block access (default deny if
                // policy active)
                // We don't fail here to allow public endpoints to proceed if they don't need
                // RLS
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
