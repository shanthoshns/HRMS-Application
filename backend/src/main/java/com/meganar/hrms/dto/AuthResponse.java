package com.meganar.hrms.dto;

/**
 * Payload returned after a successful login/signup and by GET /api/auth/me.
 *
 * {@code fullName} is the display name of the person behind the account (taken from the
 * linked employee record). The UI shows it in the top-right of every module, so it is
 * returned once at sign-in instead of being fetched per page.
 */
public class AuthResponse {
    private String token;
    private String email;
    private String role;
    private String fullName;
    /** True when the caller is still on a temporary password and must change it now. */
    private boolean mustChangePassword;
    /** Job title from the linked employee record (e.g. HR, Manager). May be null. */
    private String position;

    public AuthResponse() {
    }

    /** Kept for backward compatibility with existing callers that have no name to pass. */
    public AuthResponse(String token, String email, String role) {
        this(token, email, role, null);
    }

    public AuthResponse(String token, String email, String role, String fullName) {
        this(token, email, role, fullName, false);
    }

    public AuthResponse(String token, String email, String role, String fullName,
                        boolean mustChangePassword) {
        this.token = token;
        this.email = email;
        this.role = role;
        this.fullName = fullName;
        this.mustChangePassword = mustChangePassword;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }
}
