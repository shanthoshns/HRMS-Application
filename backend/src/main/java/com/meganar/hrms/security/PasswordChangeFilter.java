package com.meganar.hrms.security;

import com.meganar.hrms.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Blocks every protected resource while an account is still on its temporary password.
 *
 * The enforcement lives on the server rather than in the React router: hiding the menu
 * would stop nobody from calling /api/payroll directly with the token they were just
 * issued. Runs straight after JwtAuthFilter, so the principal is already resolved.
 *
 * A user in this state can do exactly three things: read who they are, change their
 * password, or sign out.
 */
@Component
public class PasswordChangeFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(PasswordChangeFilter.class);

    /** The only endpoints reachable before the temporary password has been replaced. */
    private static final Set<String> ALLOWED_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/signup",
            "/api/auth/reset-password",
            "/api/auth/change-password",
            "/api/auth/me"
    );

    private final UserRepository userRepository;

    public PasswordChangeFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Only guard the API, and never the way out of the lock itself.
        if (!path.startsWith("/api/") || ALLOWED_PATHS.contains(path)
                || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean mustChange = userRepository.findByEmail(auth.getName())
                .map(user -> user.isMustChangePassword())
                .orElse(false);

        if (!mustChange) {
            filterChain.doFilter(request, response);
            return;
        }

        log.warn("Blocked {} {} — {} must change their temporary password first",
                request.getMethod(), path, auth.getName());

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"code\":\"PASSWORD_CHANGE_REQUIRED\","
                        + "\"message\":\"You must change your temporary password "
                        + "before using the system.\"}");
    }
}
