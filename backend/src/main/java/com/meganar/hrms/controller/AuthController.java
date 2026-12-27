package com.meganar.hrms.controller;

import com.meganar.hrms.dto.AuthResponse;
import com.meganar.hrms.dto.ChangePasswordRequest;
import com.meganar.hrms.dto.LoginRequest;
import com.meganar.hrms.dto.ResetPasswordRequest;
import com.meganar.hrms.dto.SignupRequest;
import com.meganar.hrms.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.ok(authService.signup(request));
    }

    /**
     * Identity of the caller (name, email, role). Requires a valid JWT — it is not in the
     * permitAll list in SecurityConfig, so it falls under anyRequest().authenticated().
     * The UI calls this on load to keep the header name accurate after a page refresh.
     */
    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me() {
        return ResponseEntity.ok(authService.currentUser());
    }

    /**
     * Changes the signed-in user's own password, and clears the first-login lock.
     *
     * Reachable while PasswordChangeFilter is blocking everything else — that filter
     * allowlists this path so a user on a temporary password has exactly one way forward.
     */
    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            java.security.Principal principal) {
        authService.changePassword(principal.getName(), request);
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    /**
     * Forgot-password flow, in two steps against this one endpoint:
     *   - body with only an email  -> emails a single-use reset code
     *   - body with email + token + new password -> verifies the code and sets the password
     *
     * Public (permitAll). The response message comes from the service so each step is
     * described accurately; the request step is deliberately worded so it cannot reveal
     * whether an email is registered.
     */
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        String message = authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", message));
    }
}
