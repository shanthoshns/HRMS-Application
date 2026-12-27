package com.meganar.hrms.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The signed-in employee's own profile — used by the Employee self-service module.
 * Deliberately narrower than {@link EmployeeResponse}: no salary field is exposed unless
 * the caller is viewing their own record (kept here, not in the shared response, so
 * nothing else accidentally leaks it to a teammate).
 */
public class EmployeeMeResponse {

    private Long employeeId;
    private String fullName;
    private String email;
    private String phone;
    private String departmentName;
    private String roleTitle;
    private LocalDate joiningDate;
    private BigDecimal basicSalary;
    private String status;
    private boolean teamLead;
    private String managerName;
    private String profileImage;

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public void setBasicSalary(BigDecimal basicSalary) { this.basicSalary = basicSalary; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isTeamLead() { return teamLead; }
    public void setTeamLead(boolean teamLead) { this.teamLead = teamLead; }
    public String getManagerName() { return managerName; }
    public void setManagerName(String managerName) { this.managerName = managerName; }
    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }
}
