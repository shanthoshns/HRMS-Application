package com.meganar.hrms.dto;

/**
 * Result of HR creating a person: the employee row, plus what happened to their login.
 *
 * The provisioning outcome is reported separately from success/failure of the request
 * because the two can diverge — the account is created and committed even when the
 * welcome email bounces, and HR needs to see that so they can resend it.
 *
 * Deliberately carries no password field: the one-time credential goes to the employee's
 * inbox and nowhere else.
 */
public class EmployeeCreatedResponse {

    private EmployeeResponse employee;
    private String assignedRole;
    private boolean credentialsEmailed;
    private String message;
    /** Populated only when something non-fatal went wrong (e.g. email delivery). */
    private String warning;

    public EmployeeCreatedResponse() {
    }

    public EmployeeCreatedResponse(EmployeeResponse employee, String assignedRole,
                                   boolean credentialsEmailed, String message, String warning) {
        this.employee = employee;
        this.assignedRole = assignedRole;
        this.credentialsEmailed = credentialsEmailed;
        this.message = message;
        this.warning = warning;
    }

    public EmployeeResponse getEmployee() {
        return employee;
    }

    public void setEmployee(EmployeeResponse employee) {
        this.employee = employee;
    }

    public String getAssignedRole() {
        return assignedRole;
    }

    public void setAssignedRole(String assignedRole) {
        this.assignedRole = assignedRole;
    }

    public boolean isCredentialsEmailed() {
        return credentialsEmailed;
    }

    public void setCredentialsEmailed(boolean credentialsEmailed) {
        this.credentialsEmailed = credentialsEmailed;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getWarning() {
        return warning;
    }

    public void setWarning(String warning) {
        this.warning = warning;
    }
}
