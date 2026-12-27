package com.meganar.hrms.service;

import com.meganar.hrms.dto.EmployeeRequestCreateRequest;
import com.meganar.hrms.dto.EmployeeRequestResponse;
import com.meganar.hrms.dto.RequestStatsResponse;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.EmployeeRequest;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.EmployeeRequestRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class EmployeeRequestService {

    private final EmployeeRequestRepository requestRepository;
    private final EmployeeRepository employeeRepository;
    private final NotificationService notificationService;

    public EmployeeRequestService(EmployeeRequestRepository requestRepository,
                                  EmployeeRepository employeeRepository,
                                  NotificationService notificationService) {
        this.requestRepository = requestRepository;
        this.employeeRepository = employeeRepository;
        this.notificationService = notificationService;
    }

    /** List, optionally filtered by status (IN_REVIEW / APPROVED / REJECTED). */
    @Transactional(readOnly = true)
    public List<EmployeeRequestResponse> list(String statusFilter) {
        List<EmployeeRequest> rows;
        if (statusFilter == null || statusFilter.isBlank() || "ALL".equalsIgnoreCase(statusFilter)) {
            rows = requestRepository.findAllForBoard();
        } else {
            rows = requestRepository.findByStatusForBoard(parseStatus(statusFilter));
        }
        return rows.stream().map(this::toResponse).toList();
    }

    /** Full details for the Details / View dialog — works in any status (requirements 5 & 6). */
    @Transactional(readOnly = true)
    public EmployeeRequestResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public RequestStatsResponse getStats() {
        return new RequestStatsResponse(
                requestRepository.count(),
                requestRepository.countByStatus(EmployeeRequest.Status.IN_REVIEW),
                requestRepository.countByStatus(EmployeeRequest.Status.APPROVED),
                requestRepository.countByStatus(EmployeeRequest.Status.REJECTED));
    }

    /**
     * Creates a request. Called by the future Employee / Team Lead modules, never by the
     * Admin UI. New requests start IN_REVIEW so they surface on the Admin board immediately.
     */
    @Transactional
    public EmployeeRequestResponse create(EmployeeRequestCreateRequest req) {
        Employee employee = employeeRepository.findById(req.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + req.getEmployeeId()));

        EmployeeRequest r = new EmployeeRequest();
        r.setEmployee(employee);
        r.setSubject(req.getSubject().trim());
        r.setRequestType(req.getRequestType().trim());
        r.setPriority(parsePriority(req.getPriority()));
        r.setStatus(EmployeeRequest.Status.IN_REVIEW);
        r.setDetails(req.getDetails());

        EmployeeRequest saved = requestRepository.save(r);

        // A new request is private between the employee and HR — notify HR only (targeted,
        // so team leads and other employees never see it).
        notificationService.createForEach(
                employeeRepository.findHrEmployeeIds(),
                "New request from " + employee.getFullName(),
                employee.getFullName() + " — " + saved.getRequestType() + ": " + saved.getSubject());

        return toResponse(saved);
    }

    @Transactional
    public EmployeeRequestResponse approve(Long id, String remarks) {
        return review(id, EmployeeRequest.Status.APPROVED, remarks);
    }

    @Transactional
    public EmployeeRequestResponse reject(Long id, String remarks) {
        return review(id, EmployeeRequest.Status.REJECTED, remarks);
    }

    /** Optional deletion support (requirement 9 mentions "if deletion is supported"). */
    @Transactional
    public void delete(Long id) {
        EmployeeRequest r = findOrThrow(id);
        requestRepository.delete(r);
    }

    // ------------------------------------------------------------- internals

    private EmployeeRequestResponse review(Long id, EmployeeRequest.Status decision, String remarks) {
        EmployeeRequest r = findOrThrow(id);
        if (r.getStatus() != EmployeeRequest.Status.IN_REVIEW) {
            throw new InvalidOperationException(
                    "This request was already " + r.getStatus().name().toLowerCase().replace('_', ' '));
        }

        r.setStatus(decision);
        r.setRemarks(remarks);
        r.setReviewedAt(LocalDateTime.now());

        Employee reviewer = currentEmployee();
        if (reviewer != null) {
            r.setReviewedBy(reviewer.getEmployeeId());
            r.setReviewedByName(reviewer.getFullName());
        } else {
            r.setReviewedByName(currentEmail());
        }

        EmployeeRequest saved = requestRepository.save(r);

        // Tell the requesting employee the outcome — targeted, so it stays private to them
        // (the team lead does not see request notifications).
        Employee owner = saved.getEmployee();
        if (owner != null) {
            String verb = decision == EmployeeRequest.Status.APPROVED ? "approved" : "rejected";
            notificationService.createFor(owner.getEmployeeId(),
                    "Your request was " + verb,
                    saved.getSubject() + (remarks != null && !remarks.isBlank() ? " — " + remarks : ""));
        }

        return toResponse(saved);
    }

    private EmployeeRequest findOrThrow(Long id) {
        return requestRepository.findByIdForBoard(id)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found with id: " + id));
    }

    private EmployeeRequest.Status parseStatus(String raw) {
        try {
            return EmployeeRequest.Status.valueOf(raw.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            throw new InvalidOperationException("Unknown status filter: " + raw);
        }
    }

    private EmployeeRequest.Priority parsePriority(String raw) {
        if (raw == null || raw.isBlank()) return EmployeeRequest.Priority.MEDIUM;
        try {
            return EmployeeRequest.Priority.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidOperationException("Priority must be LOW, MEDIUM or HIGH");
        }
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : null;
    }

    private Employee currentEmployee() {
        String email = currentEmail();
        if (email == null) return null;
        Optional<Employee> byUser = employeeRepository.findByUser_EmailIgnoreCase(email);
        if (byUser.isPresent()) return byUser.get();
        return employeeRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    private EmployeeRequestResponse toResponse(EmployeeRequest r) {
        Employee e = r.getEmployee();
        EmployeeRequestResponse dto = new EmployeeRequestResponse();
        dto.setRequestId(r.getRequestId());
        dto.setEmployeeId(e != null ? e.getEmployeeId() : null);
        dto.setEmployeeName(e != null ? e.getFullName() : null);
        dto.setDepartment(e != null && e.getDepartment() != null ? e.getDepartment().getName() : null);
        dto.setRequestType(r.getRequestType());
        dto.setSubject(r.getSubject());
        dto.setDetails(r.getDetails());
        dto.setPriority(r.getPriority() != null ? r.getPriority().name() : null);
        dto.setStatus(r.getStatus() != null ? r.getStatus().name() : null);
        dto.setSubmittedAt(r.getCreatedAt());
        dto.setUpdatedAt(r.getUpdatedAt());
        dto.setHasAttachment(r.getAttachmentPath() != null && !r.getAttachmentPath().isBlank());
        dto.setReviewedByName(r.getReviewedByName());
        dto.setReviewedAt(r.getReviewedAt());
        dto.setRemarks(r.getRemarks());
        return dto;
    }
}
