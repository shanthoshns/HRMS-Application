package com.meganar.hrms.service;

import com.meganar.hrms.dto.AuthResponse;
import com.meganar.hrms.dto.ChangePasswordRequest;
import com.meganar.hrms.dto.LoginRequest;
import com.meganar.hrms.dto.ResetPasswordRequest;
import com.meganar.hrms.dto.SignupRequest;
import com.meganar.hrms.entity.Role;
import com.meganar.hrms.entity.User;
import com.meganar.hrms.exception.DuplicateResourceException;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.entity.Department;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.repository.DepartmentRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.RoleRepository;
import com.meganar.hrms.repository.UserRepository;
import com.meganar.hrms.security.JwtUtil;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final EmailService emailService;

    /** Reset codes are single-use and short-lived; 30 minutes is long enough to check email. */
    private static final int RESET_TOKEN_TTL_MINUTES = 30;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository userRepository,
                        RoleRepository roleRepository,
                        PasswordEncoder passwordEncoder,
                        AuthenticationManager authenticationManager,
                        JwtUtil jwtUtil,
                        LoginAttemptService loginAttemptService,
                        EmployeeRepository employeeRepository,
                        DepartmentRepository departmentRepository,
                        EmailService emailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.loginAttemptService = loginAttemptService;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.emailService = emailService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        // AVAILABILITY: refuse early while the account is locked out.
        long lockedFor = loginAttemptService.lockedMinutesRemaining(request.getEmail());
        if (lockedFor > 0) {
            throw new InvalidOperationException(
                    "Account temporarily locked after too many failed attempts. Try again in "
                            + lockedFor + " minute(s).");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (org.springframework.security.core.AuthenticationException ex) {
            loginAttemptService.recordFailure(request.getEmail());
            throw ex;
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        loginAttemptService.recordSuccess(user.getEmail());

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().getName());

        if (user.isMustChangePassword()) {
            log.info("First login with a temporary password: {}", user.getEmail());
        }

        return buildAuthResponse(token, user);
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        /*
         * CONFIDENTIALITY: account creation grants the ADMIN role, so it must not be open
         * to the public. It is allowed without authentication ONLY on a fresh install
         * (no users yet) so the first administrator can bootstrap the system. After that,
         * only a signed-in ADMIN may create accounts.
         */
        if (userRepository.count() > 0 && !currentUserIsAdmin()) {
            throw new InvalidOperationException(
                    "Only an administrator can create new accounts.");
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new ResourceNotFoundException("Default role not configured"));

        User user = new User();
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(adminRole);
        user.setActive(true);
        userRepository.save(user);

        // The first admin is also an HR person on the org chart, so they appear in the
        // employee list and can fill in their own salary/phone/joining date later. This is
        // the one place an employee row is created outside the HR "add employee" flow.
        createAdminEmployee(user);

        String token = jwtUtil.generateToken(user.getEmail(), adminRole.getName());
        return buildAuthResponse(token, user);
    }

    /**
     * Creates the employee record that shadows the bootstrap admin account and makes them
     * head of the HR department.
     *
     * Placeholder values (zero salary, today's joining date, no phone) are used for the
     * fields the admin should fill in themselves — the UI lets them edit those. The admin
     * has no "reports to", which is why manager is left null.
     */
    private void createAdminEmployee(User adminUser) {
        if (employeeRepository.existsByEmail(adminUser.getEmail())) {
            return; // already linked (e.g. re-run) — nothing to do
        }

        Employee employee = new Employee();
        employee.setUser(adminUser);
        employee.setFullName(adminUser.getFullName());
        employee.setEmail(adminUser.getEmail());
        employee.setRoleTitle("Admin");  // job title is Admin; department is HR
        employee.setJoiningDate(LocalDate.now());
        employee.setBasicSalary(BigDecimal.ZERO);
        employee.setStatus(Employee.Status.ACTIVE);
        // No manager: an administrator does not report to anyone.

        // Link to the HR department and make this person its head, if HR exists.
        departmentRepository.findByNameIgnoreCase("HR").ifPresent(dept -> {
            employee.setDepartment(dept);
        });

        Employee saved = employeeRepository.save(employee);

        departmentRepository.findByNameIgnoreCase("HR").ifPresent(dept -> {
            dept.setHeadEmployeeId(saved.getEmployeeId());
            dept.setHeadName(saved.getFullName());
            departmentRepository.save(dept);
        });

        log.info("Created HR employee record {} for bootstrap admin {}",
                saved.getEmployeeId(), adminUser.getEmail());
    }

    /**
     * Identity of the signed-in account, used by the UI to show "who am I" in every module
     * without keeping stale details in browser storage. No token is issued here — the
     * caller already holds a valid one, which is what authenticated this request.
     */
    @Transactional(readOnly = true)
    public AuthResponse currentUser() {
        org.springframework.security.core.Authentication auth =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new InvalidOperationException("Not authenticated");
        }

        User user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return buildAuthResponse(null, user);
    }

    /**
     * Human-readable name for an account.
     *
     * Prefers the linked employee record (employees.user_id → users.user_id), falls back to
     * matching on email for accounts linked only by address, and finally to the local part
     * of the email so bootstrap/admin accounts with no employee row still show something
     * sensible instead of a blank header.
     */
    private String displayNameFor(String email) {
        return employeeRepository.findByUser_EmailIgnoreCase(email)
                .or(() -> employeeRepository.findByEmailIgnoreCase(email))
                .map(com.meganar.hrms.entity.Employee::getFullName)
                .filter(name -> name != null && !name.isBlank())
                .orElseGet(() -> email == null ? null : email.split("@")[0]);
    }

    /**
     * Display name for an account, preferring the name stored on the account itself.
     *
     * Order: the account's own full_name (set for the bootstrap ADMIN at signup) ->
     * the linked employee record (HR-created people) -> the email's local part. This is
     * why the admin shows the name typed at signup while employees show the name HR typed.
     */
    /** Job title (roleTitle) from the linked employee record, or null if none. */
    private String positionFor(User user) {
        return employeeRepository.findByUser_EmailIgnoreCase(user.getEmail())
                .or(() -> employeeRepository.findByEmailIgnoreCase(user.getEmail()))
                .map(com.meganar.hrms.entity.Employee::getRoleTitle)
                .filter(t -> t != null && !t.isBlank())
                .orElse(null);
    }

    /** Builds the auth payload and attaches the employee job title for the header. */
    private AuthResponse buildAuthResponse(String token, User user) {
        AuthResponse response = new AuthResponse(token, user.getEmail(),
                user.getRole().getName(), displayNameFor(user), user.isMustChangePassword());
        response.setPosition(positionFor(user));
        return response;
    }

    private String displayNameFor(User user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName().trim();
        }
        return displayNameFor(user.getEmail());
    }

    /**
     * Replaces the signed-in user's own password and clears the temporary-password flag.
     *
     * This is the only route out of the first-login lockout enforced by
     * PasswordChangeFilter, which is why it stays reachable while that flag is set.
     */
    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new InvalidOperationException("The two new passwords do not match");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Knowing the current password is required even here: a leaked temporary
        // credential should not be enough for someone else to seize the account.
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new InvalidOperationException("Your current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new InvalidOperationException(
                    "The new password must be different from the current one");
        }

        boolean wasFirstLogin = user.isMustChangePassword();

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);

        log.info("Password changed for {}", user.getEmail());
        if (wasFirstLogin) {
            log.info("First login completed for {} — temporary password retired", user.getEmail());
        }
    }

    /**
     * Forgot-password endpoint, in two modes decided by whether a token is present.
     *
     * Ownership is now proven the same way onboarding proves it: a secret delivered to the
     * account's own inbox. Without the token step, anyone knowing an email address could
     * reset that account — which is what this replaces.
     *
     * @return a human-readable message for the UI to display
     */
    @Transactional
    public String resetPassword(ResetPasswordRequest request) {
        boolean confirming = request.getToken() != null && !request.getToken().isBlank();
        return confirming ? confirmReset(request) : requestReset(request.getEmail());
    }

    /**
     * REQUEST step: email a single-use code to the address, if an account exists.
     *
     * The reply is identical whether or not the email matches an account, so this endpoint
     * cannot be used to discover which addresses are registered. A delivery failure is
     * logged but not surfaced, for the same reason.
     */
    private String requestReset(String email) {
        String genericReply =
                "If that email is registered, a password reset code has been sent to it.";

        userRepository.findByEmail(email).ifPresentOrElse(user -> {
            String token = generateResetToken();
            user.setResetToken(token);
            user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(RESET_TOKEN_TTL_MINUTES));
            userRepository.save(user);

            String body = """
                    Hello,

                    We received a request to reset the password for your HRMS account.

                    Your reset code is:
                    %s

                    Enter it on the reset page along with your new password. The code
                    expires in %d minutes and can be used once.

                    If you did not request this, you can ignore this email — your password
                    will not change.

                    Thank you.
                    """.formatted(token, RESET_TOKEN_TTL_MINUTES);
            try {
                emailService.send(user.getEmail(), "HRMS password reset code", body);
                log.info("Password reset code sent to {}", user.getEmail());
            } catch (RuntimeException ex) {
                // Do not reveal the failure to the caller (would leak that the account exists).
                log.error("Failed to send password reset code to {}: {}",
                        user.getEmail(), ex.getMessage());
            }
        }, () -> log.info("Password reset requested for unknown email; no action taken"));

        return genericReply;
    }

    /**
     * CONFIRM step: verify the emailed code, then set the new password and invalidate the code.
     */
    private String confirmReset(ResetPasswordRequest request) {
        if (request.getNewPassword() == null || request.getNewPassword().isBlank()) {
            throw new InvalidOperationException("A new password is required");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new InvalidOperationException("The two passwords do not match");
        }

        // Look the account up BY TOKEN, not by email: the token is the proof of ownership.
        User user = userRepository.findByResetToken(request.getToken().trim())
                .orElseThrow(() -> new InvalidOperationException(
                        "That reset code is not valid. Request a new one."));

        // The email must match the token's account, so a stolen code for one address cannot
        // be aimed at another.
        if (!user.getEmail().equalsIgnoreCase(request.getEmail().trim())) {
            throw new InvalidOperationException("That reset code is not valid. Request a new one.");
        }

        if (user.getResetTokenExpiry() == null
                || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            // Clear the stale code so it cannot be retried.
            user.setResetToken(null);
            user.setResetTokenExpiry(null);
            userRepository.save(user);
            throw new InvalidOperationException("That reset code has expired. Request a new one.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        // Single-use: burn the code immediately.
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        // The user chose this password themselves, so the first-login lock is satisfied —
        // otherwise they'd be bounced to the change-password screen right after resetting.
        user.setMustChangePassword(false);
        userRepository.save(user);

        log.info("Password reset completed for {}", user.getEmail());
        return "Password updated successfully. You can now sign in.";
    }

    /** URL-safe, single-use reset code. SecureRandom so it cannot be guessed or predicted. */
    private String generateResetToken() {
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** True when the current request is authenticated as an ADMIN. */
    private boolean currentUserIsAdmin() {
        org.springframework.security.core.Authentication auth =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
