package com.meganar.hrms.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * CONFIDENTIALITY guard rail: refuses to start with a default/weak JWT signing secret.
 *
 * A predictable secret lets anyone forge an admin token, so this fails fast rather than
 * silently running an insecure deployment. Set APP_JWT_SECRET (>= 32 random chars).
 */
@Component
public class SecurityStartupCheck {

    private static final Logger log = LoggerFactory.getLogger(SecurityStartupCheck.class);
    private static final String PLACEHOLDER = "CHANGE_THIS";
    private static final int MIN_SECRET_LENGTH = 32;

    private final String jwtSecret;
    private final String dbPassword;
    private final boolean allowInsecure;

    public SecurityStartupCheck(
            @Value("${app.jwt.secret:}") String jwtSecret,
            @Value("${spring.datasource.password:}") String dbPassword,
            @Value("${app.security.allow-insecure-startup:false}") boolean allowInsecure) {
        this.jwtSecret = jwtSecret;
        this.dbPassword = dbPassword;
        this.allowInsecure = allowInsecure;
    }

    @PostConstruct
    public void verify() {
        if (jwtSecret == null || jwtSecret.isBlank() || jwtSecret.contains(PLACEHOLDER)) {
            fail("app.jwt.secret is missing or still the placeholder value. "
                    + "Set the APP_JWT_SECRET environment variable to a long random string.");
        } else if (jwtSecret.length() < MIN_SECRET_LENGTH) {
            fail("app.jwt.secret is too short (" + jwtSecret.length() + " chars). "
                    + "Use at least " + MIN_SECRET_LENGTH + " random characters.");
        }

        if (dbPassword != null && !dbPassword.isBlank() && dbPassword.length() < 8) {
            log.warn("SECURITY: the database password is very short. Consider a stronger one.");
        }
        log.info("Security startup check passed.");
    }

    private void fail(String message) {
        if (allowInsecure) {
            log.warn("SECURITY WARNING (startup allowed by app.security.allow-insecure-startup=true): {}", message);
        } else {
            throw new IllegalStateException("SECURITY: " + message
                    + "  (set app.security.allow-insecure-startup=true to override for local development)");
        }
    }
}
