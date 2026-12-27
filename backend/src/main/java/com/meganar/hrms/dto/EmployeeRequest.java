package com.meganar.hrms.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class EmployeeRequest {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    private String phone;

    @NotNull(message = "Department is required")
    private Long departmentId;

    @NotBlank(message = "Role is required")
    private String roleTitle;

    @NotNull(message = "Joining date is required")
    private LocalDate joiningDate;

    @NotNull(message = "Basic salary is required")
    @DecimalMin(value = "0.0", message = "Salary cannot be negative")
    private BigDecimal basicSalary;

    /**
     * Optional. Omitted on create (defaults to ACTIVE); sent from the edit form so an
     * employee can be moved to ON_LEAVE or INACTIVE without a separate endpoint.
     */
    @Pattern(regexp = "ACTIVE|ON_LEAVE|INACTIVE", message = "Status must be ACTIVE, ON_LEAVE or INACTIVE")
    private String status;

    /**
     * Optional login role for the account provisioned alongside the employee:
     * EMPLOYEE, TEAM_LEAD, MANAGER, HR or INTERN. Blank means EMPLOYEE (or TEAM_LEAD when
     * the person is flagged as a lead). ADMIN is not assignable here by design.
     * Ignored on update — role changes go through the team-lead endpoint.
     */
    @Pattern(regexp = "EMPLOYEE|TEAM_LEAD|HR",
            message = "Access role must be EMPLOYEE, TEAM_LEAD or HR")
    private String accessRole;

    /** Optional: the employee this person reports to (their team lead). */
    private Long managerId;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    public BigDecimal getBasicSalary() {
        return basicSalary;
    }

    public void setBasicSalary(BigDecimal basicSalary) {
        this.basicSalary = basicSalary;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAccessRole() {
        return accessRole;
    }

    public void setAccessRole(String accessRole) {
        this.accessRole = accessRole;
    }

    public Long getManagerId() {
        return managerId;
    }

    public void setManagerId(Long managerId) {
        this.managerId = managerId;
    }
}
