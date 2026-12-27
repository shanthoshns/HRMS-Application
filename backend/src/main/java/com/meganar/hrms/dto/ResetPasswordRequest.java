package com.meganar.hrms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Payload for the /auth/reset-password endpoint, which now runs in two modes:
 *
 *   1. REQUEST — only {@code email} is present. The server emails a single-use code.
 *   2. CONFIRM — {@code email}, {@code token} and the new password are present. The server
 *      verifies the code and sets the password.
 *
 * Ownership is proven by the code, which is delivered to the account's own inbox — the
 * previous version trusted whoever knew the email address. Because the request step has no
 * password, the password fields are optional at the bean-validation level and enforced
 * per-mode in AuthService; the format annotations below are null-safe and still apply when
 * a password IS supplied.
 */
public class ResetPasswordRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    private String email;

    /** Single-use code from the reset email. Absent on the request step, required to confirm. */
    private String token;

    @Size(min = 8, message = "Password must be at least 8 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$",
        message = "Password must be at least 8 characters and include an uppercase letter, a lowercase letter and a number")
    private String newPassword;

    private String confirmPassword;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
