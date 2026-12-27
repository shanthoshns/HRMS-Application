package com.meganar.hrms.controller;

import com.meganar.hrms.exception.EmailDeliveryException;
import com.meganar.hrms.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mail troubleshooting for administrators.
 *
 * Exists so a broken SMTP setup can be diagnosed without creating throwaway employees to
 * trigger a send. Restricted to ADMIN in SecurityConfig.
 *
 * Reports configuration only in terms of presence and shape — the password is described
 * ("16 characters"), never returned.
 */
@RestController
@RequestMapping("/api/admin/mail")
public class MailDiagnosticsController {

    private final EmailService emailService;

    public MailDiagnosticsController(EmailService emailService) {
        this.emailService = emailService;
    }

    /** What the application actually loaded — not what the shell thinks it exported. */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(emailService.describeConfiguration());
    }

    /**
     * Sends a harmless test message and returns the full failure chain when it doesn't
     * arrive, including the SMTP server's own reply code.
     *
     * Body: { "to": "someone@example.com" }
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> test(@RequestBody Map<String, String> body) {
        String to = body.get("to");
        Map<String, Object> result = new LinkedHashMap<>();

        if (to == null || to.isBlank()) {
            result.put("success", false);
            result.put("error", "Provide a recipient address as {\"to\": \"...\"}");
            return ResponseEntity.badRequest().body(result);
        }

        try {
            emailService.send(to, "HRMS test email",
                    "This is a test message from your HRMS installation. "
                            + "If you are reading it, onboarding emails will go out normally.");
            result.put("success", true);
            result.put("message", "Test email sent to " + to);
            return ResponseEntity.ok(result);
        } catch (EmailDeliveryException ex) {
            result.put("success", false);
            result.put("error", ex.getMessage());
            result.put("configuration", emailService.describeConfiguration());
            // 200-level would be misleading; this is a real failure the admin must fix.
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(result);
        }
    }
}
