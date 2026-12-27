package com.meganar.hrms.security;

import com.meganar.hrms.service.AuditService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * INTEGRITY control: records every state-changing request (POST/PUT/PATCH/DELETE)
 * together with the acting user, the outcome and the client IP.
 *
 * Runs after the JWT filter so the authenticated principal is available, and records
 * the request after the chain completes so the real status code is known.
 */
@Component
@Order(Integer.MAX_VALUE)
public class AuditFilter extends OncePerRequestFilter {

    private static final Set<String> AUDITED_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final AuditService auditService;

    public AuditFilter(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        filterChain.doFilter(request, response);

        if (!AUDITED_METHODS.contains(request.getMethod())) return;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = (auth != null && auth.isAuthenticated()) ? auth.getName() : null;

        auditService.record(
                actor,
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                clientIp(request),
                null);
    }

    /** Honours a reverse-proxy header when present, otherwise the socket address. */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
