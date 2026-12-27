package com.meganar.hrms.service;

import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.repository.EmployeeRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Resolves the employee record behind the signed-in account.
 *
 * The Team Lead module leans on this heavily ("my team", "my approvals"), so the lookup
 * lives in one place instead of being copy-pasted per service. Matches the linked user
 * account first, then falls back to matching on email.
 */
@Service
public class CurrentUserService {

    private final EmployeeRepository employeeRepository;

    public CurrentUserService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    /** Email of the signed-in principal, or null when unauthenticated. */
    public String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.isAuthenticated()) ? auth.getName() : null;
    }

    public boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        String target = "ROLE_" + role;
        return auth.getAuthorities().stream().anyMatch(a -> target.equals(a.getAuthority()));
    }

    /** The signed-in user's employee record, if one is linked. */
    @Transactional(readOnly = true)
    public Optional<Employee> currentEmployee() {
        String email = currentEmail();
        if (email == null) return Optional.empty();
        Optional<Employee> byUser = employeeRepository.findByUser_EmailIgnoreCase(email);
        return byUser.isPresent() ? byUser : employeeRepository.findByEmailIgnoreCase(email);
    }

    /**
     * Same as {@link #currentEmployee()} but fails with a clear message instead of empty.
     * Used by Team Lead endpoints, which are meaningless without an employee identity.
     */
    @Transactional(readOnly = true)
    public Employee requireCurrentEmployee() {
        return currentEmployee().orElseThrow(() -> new InvalidOperationException(
                "No employee record is linked to " + currentEmail()
                        + ". Ask HR to link this login to an employee before using team features."));
    }
}
