package com.meganar.hrms.dto;

import java.time.LocalDate;

/** One member of a team lead's team. Mirrors the employee record — no duplicate table. */
public class TeamMemberResponse {

    private Long employeeId;
    private String fullName;
    private String email;
    private String phone;
    private String department;
    private String roleTitle;
    private String status;
    private LocalDate joiningDate;

    public TeamMemberResponse() {
    }

    public TeamMemberResponse(Long employeeId, String fullName, String email, String phone,
                              String department, String roleTitle, String status, LocalDate joiningDate) {
        this.employeeId = employeeId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.roleTitle = roleTitle;
        this.status = status;
        this.joiningDate = joiningDate;
    }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
}
