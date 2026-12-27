package com.meganar.hrms.service;

import com.meganar.hrms.dto.EmployeeCreatedResponse;
import com.meganar.hrms.dto.EmployeeRequest;
import com.meganar.hrms.dto.EmployeeResponse;
import com.meganar.hrms.dto.PageResponse;
import com.meganar.hrms.entity.Department;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.User;
import com.meganar.hrms.exception.DuplicateResourceException;
import com.meganar.hrms.exception.EmailDeliveryException;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.DepartmentRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.RoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class EmployeeService {

    /** Guard rail so a caller can't ask for 10,000 rows in one page. */
    private static final int MAX_PAGE_SIZE = 100;

    /** Columns the client is allowed to sort by, mapped to entity properties. */
    private static final Set<String> SORTABLE = Set.of(
            "fullName", "email", "roleTitle", "joiningDate", "basicSalary", "status", "employeeId");

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final RoleRepository roleRepository;
    private final UserProvisioningService userProvisioningService;
    private final EmailService emailService;

    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentRepository departmentRepository,
                           RoleRepository roleRepository,
                           UserProvisioningService userProvisioningService,
                           EmailService emailService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.roleRepository = roleRepository;
        this.userProvisioningService = userProvisioningService;
        this.emailService = emailService;
    }

    /**
     * Paged, searched and filtered listing. All three happen in the database — the
     * frontend never receives rows it isn't showing.
     */
    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> search(String search, Long departmentId, String status,
                                                 int page, int size, String sortBy, String direction) {
        String normalisedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Employee.Status statusFilter = parseStatus(status);

        String sortProperty = SORTABLE.contains(sortBy) ? sortBy : "employeeId";
        Sort.Direction sortDirection = "asc".equalsIgnoreCase(direction)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(sortDirection, sortProperty));

        Page<Employee> result = employeeRepository.searchPaged(
                normalisedSearch, departmentId, statusFilter, pageable);

        return PageResponse.from(result, this::toResponse);
    }

    /**
     * Whole roster, unpaged. Attendance, Payroll and Reports call this so they are always
     * working from the same employee list the Employees screen manages.
     */
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getLookup() {
        return employeeRepository.findAllForLookup().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getById(Long id) {
        return toResponse(findEmployeeOrThrow(id));
    }

    /**
     * Creates an employee AND the login account that goes with it.
     *
     * Everything up to and including the account link is one transaction: if the employee
     * save, the user creation or the role lookup fails, nothing is left behind. Emailing is
     * deliberately outside that guarantee — see the catch block.
     */
    @Transactional
    public EmployeeCreatedResponse create(EmployeeRequest request) {
        if (employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An employee with this email already exists");
        }

        Department department = findDepartmentOrThrow(request.getDepartmentId());

        Employee employee = new Employee();
        applyRequest(employee, request, department);

        // New employees are ACTIVE unless the caller says otherwise.
        Employee.Status status = parseStatus(request.getStatus());
        employee.setStatus(status != null ? status : Employee.Status.ACTIVE);

        // A person given TEAM_LEAD access is a team lead on the org chart too, so they can
        // immediately be picked as someone's "reports to".
        if ("TEAM_LEAD".equalsIgnoreCase(request.getAccessRole())) {
            employee.setTeamLead(true);
        }

        Employee saved = employeeRepository.save(employee);

        UserProvisioningService.ProvisionedAccount account =
                userProvisioningService.createAccountFor(saved, request.getAccessRole());
        // Persist the employees.user_id -> users.user_id link written by the provisioner.
        saved = employeeRepository.save(saved);

        String assignedRole = account.user().getRole().getName();
        log.info("Employee {} created with linked account {} (role {})",
                saved.getEmployeeId(), account.user().getUserId(), assignedRole);

        boolean emailed = true;
        String warning = null;
        try {
            emailService.sendWelcomeEmail(
                    saved.getEmail(), saved.getFullName(), account.temporaryPassword());
        } catch (EmailDeliveryException ex) {
            /*
             * INTENTIONAL: no rollback. The employee and their account are real and usable;
             * only the notification failed. Swallowing the exception here keeps the
             * transaction alive so HR gets a working record plus a warning, instead of
             * losing the whole entry because an SMTP server was down.
             */
            emailed = false;
            warning = "The account was created but the welcome email could not be sent ("
                    + ex.getMessage() + "). Use \"Resend credentials\" once email is working.";
            log.error("Welcome email FAILED for employee {} <{}>: {}",
                    saved.getEmployeeId(), saved.getEmail(), ex.getMessage());
        }

        String message = emailed
                ? "Employee created successfully. Login credentials have been sent to the employee's email."
                : "Employee created successfully, but the credentials email could not be delivered.";

        return new EmployeeCreatedResponse(toResponse(saved), assignedRole, emailed, message, warning);
    }

    /**
     * Re-issues and re-sends login credentials for an employee.
     *
     * Covers two cases: the welcome email failed, and legacy employees created before
     * provisioning existed (no linked account at all) — those get one created now.
     *
     * The previous password stops working, by design. The system only ever stored a hash,
     * so "resend the same password" is not something it can do.
     */
    @Transactional
    public EmployeeCreatedResponse resendCredentials(Long employeeId) {
        Employee employee = findEmployeeOrThrow(employeeId);

        String temporaryPassword;
        String assignedRole;

        if (employee.getUser() == null) {
            UserProvisioningService.ProvisionedAccount account =
                    userProvisioningService.createAccountFor(employee, null);
            employeeRepository.save(employee);
            temporaryPassword = account.temporaryPassword();
            assignedRole = account.user().getRole().getName();
        } else {
            temporaryPassword = userProvisioningService.resetTemporaryPassword(employee.getUser());
            assignedRole = employee.getUser().getRole().getName();
        }

        try {
            emailService.sendWelcomeEmail(
                    employee.getEmail(), employee.getFullName(), temporaryPassword);
        } catch (EmailDeliveryException ex) {
            log.error("Credential resend FAILED for employee {} <{}>: {}",
                    employeeId, employee.getEmail(), ex.getMessage());
            /*
             * Here the email IS the deliverable — the new password exists only in this
             * message. Rolling back would leave the person locked out with a credential
             * nobody holds, so we fail loudly and let HR retry once SMTP is fixed.
             */
            throw new InvalidOperationException(
                    "Could not send the credentials email: " + ex.getMessage());
        }

        return new EmployeeCreatedResponse(toResponse(employee), assignedRole, true,
                "New login credentials have been sent to " + employee.getEmail() + ".", null);
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = findEmployeeOrThrow(id);

        if (!employee.getEmail().equalsIgnoreCase(request.getEmail())
                && employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An employee with this email already exists");
        }

        Department department = findDepartmentOrThrow(request.getDepartmentId());
        applyRequest(employee, request, department);

        Employee.Status status = parseStatus(request.getStatus());
        if (status != null) {
            employee.setStatus(status);
        }

        return toResponse(employeeRepository.save(employee));
    }

    /**
     * Hard delete.
     *
     * attendance, leave_requests, payroll and employee_requests all declare
     * ON DELETE CASCADE against employees, so PostgreSQL removes those rows for us.
     * departments.head_employee_id does NOT cascade, so it is released first —
     * otherwise deleting a department head fails on a foreign key violation.
     */
    @Transactional
    public void delete(Long id) {
        Employee employee = findEmployeeOrThrow(id);
        departmentRepository.clearHeadEmployee(id);

        /*
         * employees.user_id is ON DELETE SET NULL, so the login would survive the employee
         * and keep working. Deactivate it first: someone who has left must not be able to
         * sign in. The row itself is kept so audit logs still resolve to a real account.
         */
        User account = employee.getUser();
        if (account != null && account.isActive()) {
            account.setActive(false);
            log.info("Deactivated login {} because employee {} was deleted",
                    account.getEmail(), id);
        }

        employeeRepository.delete(employee);
        employeeRepository.flush();
    }

    // ------------------------------------------------------------- internals

    private Employee findEmployeeOrThrow(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));
    }

    private Department findDepartmentOrThrow(Long departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
    }

    private Employee.Status parseStatus(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Employee.Status.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException("Unknown employee status: " + raw);
        }
    }

    private void applyRequest(Employee employee, EmployeeRequest request, Department department) {
        employee.setFullName(request.getFullName().trim());
        employee.setEmail(request.getEmail().trim().toLowerCase());
        employee.setPhone(request.getPhone());
        employee.setDepartment(department);
        employee.setRoleTitle(request.getRoleTitle().trim());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setBasicSalary(request.getBasicSalary());
        applyManager(employee, request.getManagerId());
    }

    /**
     * Promotes or demotes an employee as a team lead.
     *
     * When they have a linked login account, their role is synced so they land on the
     * Team Lead panel at sign-in. Admin and HR accounts are never re-roled — an HR manager
     * who also leads a team keeps their HR access.
     */
    @Transactional
    public EmployeeResponse setTeamLead(Long employeeId, boolean makeLead) {
        Employee employee = findEmployeeOrThrow(employeeId);

        if (!makeLead) {
            long reports = employeeRepository.countByManager_EmployeeId(employeeId);
            if (reports > 0) {
                throw new InvalidOperationException(
                        employee.getFullName() + " still has " + reports
                                + (reports == 1 ? " direct report" : " direct reports")
                                + ". Reassign them before removing team lead status.");
            }
        }

        employee.setTeamLead(makeLead);
        syncLoginRole(employee, makeLead);
        return toResponse(employeeRepository.save(employee));
    }

    /** Keeps the login role in step with team-lead status, without touching ADMIN/HR. */
    private void syncLoginRole(Employee employee, boolean makeLead) {
        User account = employee.getUser();
        if (account == null || account.getRole() == null) return;

        String current = account.getRole().getName();
        if ("ADMIN".equals(current) || "HR".equals(current)) return;

        String target = makeLead ? "TEAM_LEAD" : "EMPLOYEE";
        if (target.equals(current)) return;

        roleRepository.findByName(target).ifPresent(account::setRole);
    }

    /**
     * Links the employee to their reporting team lead. Guards against self-reporting and
     * against a one-step cycle (A reports to B while B reports to A).
     */
    private void applyManager(Employee employee, Long managerId) {
        if (managerId == null) {
            employee.setManager(null);
            return;
        }
        if (managerId.equals(employee.getEmployeeId())) {
            throw new InvalidOperationException("An employee cannot report to themselves");
        }
        Employee manager = employeeRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reporting manager not found with id: " + managerId));

        if (!manager.isTeamLead()) {
            throw new InvalidOperationException(
                    manager.getFullName() + " is not a team lead. Use \"Make TL\" on the "
                            + "Employees screen first.");
        }

        if (employee.getEmployeeId() != null
                && manager.getManager() != null
                && employee.getEmployeeId().equals(manager.getManager().getEmployeeId())) {
            throw new InvalidOperationException(
                    manager.getFullName() + " already reports to this employee");
        }
        employee.setManager(manager);
    }

    private EmployeeResponse toResponse(Employee e) {
        return EmployeeResponse.builder()
                .employeeId(e.getEmployeeId())
                .fullName(e.getFullName())
                .email(e.getEmail())
                .phone(e.getPhone())
                .departmentId(e.getDepartment() != null ? e.getDepartment().getDepartmentId() : null)
                .departmentName(e.getDepartment() != null ? e.getDepartment().getName() : null)
                .roleTitle(e.getRoleTitle())
                .joiningDate(e.getJoiningDate())
                .basicSalary(e.getBasicSalary())
                .status(e.getStatus().name())
                .profileImage(e.getProfileImage())
                .managerId(e.getManager() != null ? e.getManager().getEmployeeId() : null)
                .managerName(e.getManager() != null ? e.getManager().getFullName() : null)
                .teamLead(e.isTeamLead())
                .build();
    }
}
