package com.meganar.hrms.service;

import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.Role;
import com.meganar.hrms.entity.User;
import com.meganar.hrms.exception.DuplicateResourceException;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.RoleRepository;
import com.meganar.hrms.repository.UserRepository;
import com.meganar.hrms.security.TemporaryPasswordGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Creates and maintains the login account that sits behind an employee record.
 *
 * HR never types a password: every account starts with a generated one-time credential
 * that is BCrypt-hashed before it touches the database, and the account is flagged so the
 * holder must replace it at first login.
 *
 * Runs inside the caller's transaction on purpose — if employee creation rolls back, the
 * half-made account goes with it.
 */
@Service
public class UserProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(UserProvisioningService.class);

    /**
     * Roles HR may hand out from the employee form.
     *
     * ADMIN is deliberately absent: it belongs to the bootstrap signup only, so a
     * compromised HR session cannot mint an administrator.
     */
    public static final Set<String> ASSIGNABLE_ROLES =
            Set.of("EMPLOYEE", "TEAM_LEAD", "HR");

    private static final String DEFAULT_ROLE = "EMPLOYEE";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final TemporaryPasswordGenerator passwordGenerator;

    public UserProvisioningService(UserRepository userRepository,
                                   RoleRepository roleRepository,
                                   PasswordEncoder passwordEncoder,
                                   TemporaryPasswordGenerator passwordGenerator) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordGenerator = passwordGenerator;
    }

    /**
     * The account plus the plaintext one-time password.
     *
     * The password lives in memory just long enough to be emailed; it is never persisted,
     * logged, or returned through a controller.
     */
    public record ProvisionedAccount(User user, String temporaryPassword) {
    }

    /**
     * Creates the login account for a freshly saved employee and links the two records
     * ({@code employees.user_id -> users.user_id}).
     *
     * @param employee     an already-persisted employee
     * @param requestedRole role name from the HR form; falls back to EMPLOYEE / TEAM_LEAD
     * @return the account and its one-time password, for emailing
     */
    @Transactional
    public ProvisionedAccount createAccountFor(Employee employee, String requestedRole) {
        String email = employee.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException(
                    "A login account already exists for " + email);
        }

        Role role = resolveRole(requestedRole, employee);

        String temporaryPassword = passwordGenerator.generate();

        User account = new User();
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(temporaryPassword));  // hash only
        account.setRole(role);
        account.setActive(true);
        account.setMustChangePassword(true);
        userRepository.save(account);

        employee.setUser(account);

        log.info("User account created for employee {} ({}) with role {}",
                employee.getEmployeeId(), email, role.getName());

        return new ProvisionedAccount(account, temporaryPassword);
    }

    /**
     * Issues a fresh one-time password for an existing account — used when the welcome
     * email failed and HR asks to resend the credentials. Any password the person had
     * already chosen stops working, which is the point: nobody can resend the *old*
     * credential because the system never kept it.
     */
    @Transactional
    public String resetTemporaryPassword(User account) {
        String temporaryPassword = passwordGenerator.generate();
        account.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        account.setMustChangePassword(true);
        userRepository.save(account);

        log.info("Temporary password reissued for {}", account.getEmail());
        return temporaryPassword;
    }

    /**
     * Looks the role up by name — IDs are never hardcoded, so reseeding the roles table
     * in a different order cannot silently grant the wrong access.
     */
    private Role resolveRole(String requestedRole, Employee employee) {
        String roleName = (requestedRole == null || requestedRole.isBlank())
                ? defaultRoleFor(employee)
                : requestedRole.trim().toUpperCase();

        if (!ASSIGNABLE_ROLES.contains(roleName)) {
            throw new InvalidOperationException(
                    "Role " + roleName + " cannot be assigned here. Allowed roles: "
                            + String.join(", ", ASSIGNABLE_ROLES));
        }

        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Role " + roleName + " is not configured in the roles table"));
    }

    /** Team leads land on the TL panel; everyone else is a plain employee. */
    private String defaultRoleFor(Employee employee) {
        return employee.isTeamLead() ? "TEAM_LEAD" : DEFAULT_ROLE;
    }
}
