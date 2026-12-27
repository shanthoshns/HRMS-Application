package com.meganar.hrms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Payload used by the (future) Employee and Team Lead modules to raise a request.
 * The Admin module never calls this — it only reviews (requirement 2).
 */
public class EmployeeRequestCreateRequest {

    @NotNull(message = "Employee is required")
    private Long employeeId;

    @NotBlank(message = "Subject is required")
    private String subject;

    @NotBlank(message = "Request type is required")
    private String requestType;

    /** LOW | MEDIUM | HIGH — defaults to MEDIUM when omitted. */
    private String priority;

    private String details;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getRequestType() {
        return requestType;
    }

    public void setRequestType(String requestType) {
        this.requestType = requestType;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }
}
