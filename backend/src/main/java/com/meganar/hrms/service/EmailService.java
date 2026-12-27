package com.meganar.hrms.service;

import com.meganar.hrms.exception.EmailDeliveryException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single outbound-mail entry point for the whole application.
 *
 * SMTP host, port and credentials come from application.properties (spring.mail.*) and
 * are expected to be supplied by environment variables in production — nothing is
 * hardcoded here.
 *
 * The JavaMailSender bean only exists when spring.mail.host is configured, so it is
 * resolved through an ObjectProvider: an unconfigured environment starts normally and
 * simply reports "email not configured" instead of crashing at boot.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:true}")
    private boolean enabled;

    /**
     * Escape hatch: allow the app to start even when mail is enabled but unconfigured.
     * Off by default so a silent misconfiguration cannot slip into production — the usual
     * cause is environment variables that never reached the JVM (set in the wrong shell,
     * or written inside application.properties, which does not make them environment
     * variables). Set MAIL_ALLOW_UNCONFIGURED=true, or MAIL_ENABLED=false, to bypass.
     */
    @Value("${app.mail.allow-unconfigured:false}")
    private boolean allowUnconfigured;

    @Value("${app.mail.from:}")
    private String from;

    /** Where the welcome email tells people to sign in. */
    @Value("${app.mail.login-url:http://localhost:5173/login}")
    private String loginUrl;

    @Value("${spring.mail.host:}")
    private String host;

    @Value("${spring.mail.port:0}")
    private int port;

    @Value("${spring.mail.username:}")
    private String username;

    /**
     * Read ONLY to report its length and whether it contains spaces — the value itself is
     * never logged or returned. Gmail shows app passwords as "abcd efgh ijkl mnop", and a
     * pasted-with-spaces or unset password is by far the most common cause of
     * "Authentication failed".
     */
    @Value("${spring.mail.password:}")
    private String password;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    /**
     * Prints the effective mail configuration once at startup, so a missing environment
     * variable is obvious in the log instead of surfacing later as a failed send.
     * Credentials are described, never printed.
     */
    @PostConstruct
    void logConfiguration() {
        log.info("Mail configuration: enabled={} host={} port={} username={} from={} password={}",
                enabled, blankAsUnset(host), port, blankAsUnset(username),
                blankAsUnset(effectiveFrom()), describePassword());
        if ((from == null || from.isBlank()) && !effectiveFrom().isBlank()) {
            log.info("app.mail.from is not set; sending as the SMTP account {} instead.",
                    effectiveFrom());
        }
        if (enabled) {
            boolean userMissing = username == null || username.isBlank();
            boolean passMissing = password == null || password.isBlank();

            if (userMissing || passMissing) {
                String missing = (userMissing ? "MAIL_USERNAME " : "")
                        + (passMissing ? "MAIL_PASSWORD" : "");
                String message =
                        "Email is enabled but " + missing.trim() + " did not reach the "
                        + "application (it read as blank). Environment variables must be set "
                        + "in the SAME process that runs the app — putting them inside "
                        + "application.properties does NOT make them environment variables, and "
                        + "'set X=...' in one terminal does not reach an app started elsewhere. "
                        + "Use the launcher (deploy/run.bat) or your IDE's run configuration. "
                        + "To start without email, set MAIL_ENABLED=false; to start anyway, set "
                        + "MAIL_ALLOW_UNCONFIGURED=true.";
                if (allowUnconfigured) {
                    log.warn("MAIL MISCONFIGURED (startup allowed by MAIL_ALLOW_UNCONFIGURED=true): {}",
                            message);
                } else {
                    throw new IllegalStateException(message);
                }
            } else if (password.replaceAll("\\s", "").length() != 16) {
                log.warn("SMTP password is {} characters after removing whitespace. A Gmail "
                        + "app password is exactly 16 — check you pasted the app password "
                        + "and not the account password.",
                        password.replaceAll("\\s", "").length());
            }
            String sender = effectiveFrom();
            if (!sender.isBlank() && username != null && !username.isBlank()
                    && !sender.toLowerCase().contains(username.toLowerCase())) {
                log.warn("Sender address ({}) does not contain the authenticated account ({}). "
                        + "Gmail refuses to send as an unrelated address.", sender, username);
            }
        }
    }

    /** Configuration snapshot for the admin diagnostics endpoint. Contains no secrets. */
    public Map<String, Object> describeConfiguration() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("enabled", enabled);
        status.put("senderBeanPresent", mailSenderProvider.getIfAvailable() != null);
        status.put("host", blankAsUnset(host));
        status.put("port", port);
        status.put("username", blankAsUnset(username));
        status.put("from", blankAsUnset(effectiveFrom()));
        status.put("fromExplicitlySet", from != null && !from.isBlank());
        status.put("password", describePassword());
        status.put("loginUrl", loginUrl);
        return status;
    }

    /**
     * Describes the password without revealing it: length is enough to tell "unset" from
     * "16-character app password" from "pasted with spaces".
     */
    private String describePassword() {
        if (password == null || password.isBlank()) return "NOT SET";
        return password.length() + " characters"
                + (password.contains(" ") ? " (contains spaces - stripped automatically)" : "")
                + (password.length() == 16 ? " (looks like a Gmail app password)" : "");
    }

    private String blankAsUnset(String value) {
        return (value == null || value.isBlank()) ? "NOT SET" : value;
    }

    /**
     * Sends the onboarding email carrying the one-time password.
     *
     * @throws EmailDeliveryException when the message could not be sent — the caller
     *         decides what to do about it (provisioning is never rolled back for this).
     */
    public void sendWelcomeEmail(String toEmail, String fullName, String temporaryPassword) {
        String body = """
                Hello %s,

                Your HRMS account has been created successfully.

                Login Email:
                %s

                Temporary Password:
                %s

                Please log in using these credentials at:
                %s

                For security reasons, you must change your password immediately after your
                first login. This temporary password stops working once you do.

                Thank you.
                """.formatted(fullName, toEmail, temporaryPassword, loginUrl);

        send(toEmail, "Welcome to HRMS", body);
        // NOTE: the password is in the message body only. It is never logged, here or anywhere.
        log.info("Welcome email sent to {}", toEmail);
    }

    /**
     * Sender address to put on outgoing mail.
     *
     * Defaults to the authenticated SMTP account when app.mail.from is not set. Gmail
     * rejects mail sent as an unrelated address anyway, so the account itself is both the
     * safest default and almost always the intended one — no reason to fail a send over a
     * property that is nearly always a copy of another property.
     */
    private String effectiveFrom() {
        if (from != null && !from.isBlank()) return from.trim();
        return username == null ? "" : username.trim();
    }

    /**
     * Unwraps the exception chain. Spring wraps the useful part — Gmail's actual reply,
     * e.g. "535-5.7.8 Username and Password not accepted" — several layers down, and the
     * outer message ("Authentication failed") says nothing about why.
     */
    private String rootCauseMessage(Throwable ex) {
        Throwable current = ex;
        StringBuilder chain = new StringBuilder(String.valueOf(ex.getMessage()));
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
            if (current.getMessage() != null && !chain.toString().contains(current.getMessage())) {
                chain.append(" | ").append(current.getMessage());
            }
        }
        return chain.toString().replaceAll("\\s+", " ").trim();
    }

    /** Generic plain-text send. Kept public so other modules can reuse the transport. */
    public void send(String toEmail, String subject, String body) {
        if (!enabled) {
            throw new EmailDeliveryException(
                    "Email sending is disabled (app.mail.enabled=false).");
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw new EmailDeliveryException(
                    "No mail server is configured. Set spring.mail.* in application.properties.");
        }
        String sender = effectiveFrom();
        if (sender.isBlank()) {
            throw new EmailDeliveryException(
                    "No sender address is configured. Set app.mail.from (or spring.mail.username) "
                            + "in application.properties.");
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception ex) {
            // Full stack trace to the log; the caller only gets the readable summary.
            log.error("SMTP send to {} failed", toEmail, ex);
            throw new EmailDeliveryException(
                    "Could not send email to " + toEmail + ": " + rootCauseMessage(ex), ex);
        }
    }
}
