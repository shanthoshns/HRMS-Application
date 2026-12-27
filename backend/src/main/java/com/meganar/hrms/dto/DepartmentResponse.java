package com.meganar.hrms.dto;

public class DepartmentResponse {
    private Long departmentId;
    private String name;
    private String headName;
    private Long headEmployeeId;
    private long employeeCount;

    public DepartmentResponse() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final DepartmentResponse target = new DepartmentResponse();

        public Builder departmentId(Long departmentId) {
            target.departmentId = departmentId;
            return this;
        }

        public Builder name(String name) {
            target.name = name;
            return this;
        }

        public Builder headName(String headName) {
            target.headName = headName;
            return this;
        }

        public Builder headEmployeeId(Long headEmployeeId) {
            target.headEmployeeId = headEmployeeId;
            return this;
        }

        public Builder employeeCount(long employeeCount) {
            target.employeeCount = employeeCount;
            return this;
        }

        public DepartmentResponse build() {
            return target;
        }
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getHeadName() {
        return headName;
    }

    public void setHeadName(String headName) {
        this.headName = headName;
    }

    public Long getHeadEmployeeId() {
        return headEmployeeId;
    }

    public void setHeadEmployeeId(Long headEmployeeId) {
        this.headEmployeeId = headEmployeeId;
    }

    public long getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(long employeeCount) {
        this.employeeCount = employeeCount;
    }
}
