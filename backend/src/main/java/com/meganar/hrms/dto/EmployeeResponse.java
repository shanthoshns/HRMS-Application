package com.meganar.hrms.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class EmployeeResponse {
    private Long employeeId;
    private String fullName;
    private String email;
    private String phone;
    private Long departmentId;
    private String departmentName;
    private String roleTitle;
    private LocalDate joiningDate;
    private BigDecimal basicSalary;
    private String status;
    private String profileImage;
    private Long managerId;
    private String managerName;
    private boolean teamLead;

    public EmployeeResponse() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final EmployeeResponse target = new EmployeeResponse();

        public Builder employeeId(Long employeeId) {
            target.employeeId = employeeId;
            return this;
        }

        public Builder fullName(String fullName) {
            target.fullName = fullName;
            return this;
        }

        public Builder email(String email) {
            target.email = email;
            return this;
        }

        public Builder phone(String phone) {
            target.phone = phone;
            return this;
        }

        public Builder departmentId(Long departmentId) {
            target.departmentId = departmentId;
            return this;
        }

        public Builder departmentName(String departmentName) {
            target.departmentName = departmentName;
            return this;
        }

        public Builder roleTitle(String roleTitle) {
            target.roleTitle = roleTitle;
            return this;
        }

        public Builder joiningDate(LocalDate joiningDate) {
            target.joiningDate = joiningDate;
            return this;
        }

        public Builder basicSalary(BigDecimal basicSalary) {
            target.basicSalary = basicSalary;
            return this;
        }

        public Builder status(String status) {
            target.status = status;
            return this;
        }

        public Builder profileImage(String profileImage) {
            target.profileImage = profileImage;
            return this;
        }

        public Builder managerId(Long managerId) {
            target.managerId = managerId;
            return this;
        }

        public Builder managerName(String managerName) {
            target.managerName = managerName;
            return this;
        }

        public Builder teamLead(boolean teamLead) {
            target.teamLead = teamLead;
            return this;
        }

        public EmployeeResponse build() {
            return target;
        }
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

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

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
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

    public String getProfileImage() {
        return profileImage;
    }

    public void setProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    public Long getManagerId() {
        return managerId;
    }

    public void setManagerId(Long managerId) {
        this.managerId = managerId;
    }

    public String getManagerName() {
        return managerName;
    }

    public void setManagerName(String managerName) {
        this.managerName = managerName;
    }

    public boolean isTeamLead() {
        return teamLead;
    }

    public void setTeamLead(boolean teamLead) {
        this.teamLead = teamLead;
    }
}
