package com.meganar.hrms.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Payload the Employee module uses to raise a request to HR (certificate, WFH, equipment,
 * etc.). The employee is always the signed-in caller — see {@link MyLeaveApplyRequest}
 * for why there is no employeeId field here.
 */
public class MyEmployeeRequestCreateRequest {

    @NotBlank(message = "Subject is required")
    private String subject;

    @NotBlank(message = "Request type is required")
    private String requestType;

    /** LOW | MEDIUM | HIGH — defaults to MEDIUM when omitted. */
    private String priority;

    private String details;
    private java.time.LocalDate dateNeededBy;

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getRequestType() { return requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public java.time.LocalDate getDateNeededBy() { return dateNeededBy; }
    public void setDateNeededBy(java.time.LocalDate dateNeededBy) { this.dateNeededBy = dateNeededBy; }
}
