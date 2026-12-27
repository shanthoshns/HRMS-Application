package com.meganar.hrms.service;

import com.meganar.hrms.dto.LeaveCreateRequest;
import com.meganar.hrms.dto.LeaveRequestResponse;
import com.meganar.hrms.dto.RequestStatsResponse;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.LeaveRequest;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.LeaveRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class LeaveRequestService {

    private static final Logger log = LoggerFactory.getLogger(LeaveRequestService.class);

    /**
     * Leave routing threshold. A leave of this many days or MORE must go to HR (the team
     * lead can only Move to HR). Shorter leaves (strictly fewer days) are handled by the
     * team lead directly. So 5 days counts as "long" and goes to HR.
     */
    public static final int HR_THRESHOLD_DAYS = 5;

    private final LeaveRequestRepository leaveRepository;
    private final EmployeeRepository employeeRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    public LeaveRequestService(LeaveRequestRepository leaveRepository,
                               EmployeeRepository employeeRepository,
                               FileStorageService fileStorageService,
                               NotificationService notificationService) {
        this.leaveRepository = leaveRepository;
        this.employeeRepository = employeeRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    /** Inclusive day count of a leave: fromDate and toDate both counted. */
    public static long leaveDays(java.time.LocalDate from, java.time.LocalDate to) {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> list(String statusFilter) {
        List<LeaveRequest> rows;
        if (statusFilter == null || statusFilter.isBlank() || "ALL".equalsIgnoreCase(statusFilter)) {
            rows = leaveRepository.findAllForBoard();
        } else {
            rows = leaveRepository.findByStatusForBoard(parseStatus(statusFilter));
        }
        return rows.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public LeaveRequestResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public RequestStatsResponse getStats() {
        long total = leaveRepository.count();
        long pending = leaveRepository.countByStatus(LeaveRequest.Status.PENDING);
        long approved = leaveRepository.countByStatus(LeaveRequest.Status.APPROVED)
                + leaveRepository.countByStatus(LeaveRequest.Status.APPROVED_BY_TL);
        long rejected = leaveRepository.countByStatus(LeaveRequest.Status.REJECTED);
        return new RequestStatsResponse(total, pending, approved, rejected);
    }

    /** Backwards-compatible entry point (no certificate) for callers that pass none. */
    @Transactional
    public LeaveRequestResponse create(LeaveCreateRequest req) {
        return create(req, null);
    }

    /**
     * Creates a leave request, applying the duration rule:
     *
     *   - {@code < HR_THRESHOLD_DAYS} (5): the team lead handles it directly.
     *   - {@code >= HR_THRESHOLD_DAYS}: the team lead can only Move to HR; HR then decides.
     *   Certificate is optional and not required.
     *
     * On submission the employee's team lead is notified.
     */
    @Transactional
    public LeaveRequestResponse create(LeaveCreateRequest req, MultipartFile certificate) {
        Employee employee = employeeRepository.findById(req.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + req.getEmployeeId()));
        if (req.getToDate().isBefore(req.getFromDate())) {
            throw new InvalidOperationException("End date cannot be before start date");
        }

        long days = leaveDays(req.getFromDate(), req.getToDate());
        boolean longLeave = days >= HR_THRESHOLD_DAYS;

        LeaveRequest lr = new LeaveRequest();
        lr.setEmployee(employee);
        lr.setLeaveType(req.getLeaveType().trim());
        lr.setFromDate(req.getFromDate());
        lr.setToDate(req.getToDate());
        lr.setReason(req.getReason());
        lr.setStatus(LeaveRequest.Status.PENDING);

        // Certificate is optional now (requirement dropped). Keep it if one was sent.
        if (certificate != null && !certificate.isEmpty()) {
            lr.setCertificatePath(fileStorageService.storeCertificate(certificate));
        }

        LeaveRequest saved = leaveRepository.save(lr);

        String detail = employee.getFullName() + " — " + lr.getLeaveType()
                + " (" + lr.getFromDate() + " to " + lr.getToDate()
                + ", " + days + " day" + (days == 1 ? "" : "s") + ")";
        Employee manager = employee.getManager();

        if (longLeave) {
            // >= 5 days: goes to HR. The team lead can only Move to HR.
            // Notify the team lead directly (targeted — the employee must not see a
            // "new leave request from [themselves]" broadcast).
            if (manager != null) {
                notificationService.createFor(manager.getEmployeeId(),
                        "New leave request from " + employee.getFullName()
                                + " (needs Move to HR — " + days + " days)", detail);
            }
            log.info("Long leave {} ({} days) created for {} — routes to HR",
                    saved.getLeaveId(), days, employee.getFullName());
        } else {
            // < 5 days: the team lead decides. Notify the TL to act (targeted), and HR as FYI.
            if (manager != null) {
                notificationService.createFor(manager.getEmployeeId(),
                        "New leave request from " + employee.getFullName(), detail);
            }
            // FYI to HR only (targeted) that a short leave was filed — the TL still decides it.
            notificationService.createForEach(
                    employeeRepository.findHrEmployeeIds(),
                    "Leave filed: " + employee.getFullName() + " (" + days + " days, with team lead)",
                    detail);
            log.info("Short leave {} ({} days) created for {}; TL notified, HR informed",
                    saved.getLeaveId(), days, employee.getFullName());
        }

        return toResponse(saved);
    }

    @Transactional
    public LeaveRequestResponse approve(Long id) {
        return review(id, LeaveRequest.Status.APPROVED);
    }

    @Transactional
    public LeaveRequestResponse reject(Long id) {
        return review(id, LeaveRequest.Status.REJECTED);
    }

    @Transactional
    public void delete(Long id) {
        leaveRepository.delete(findOrThrow(id));
    }

    // ------------------------------------------------------------- internals

    private LeaveRequestResponse review(Long id, LeaveRequest.Status decision) {
        LeaveRequest lr = findOrThrow(id);
        if (lr.getStatus() == LeaveRequest.Status.APPROVED
                || lr.getStatus() == LeaveRequest.Status.REJECTED) {
            throw new InvalidOperationException(
                    "This request was already " + lr.getStatus().name().toLowerCase());
        }

        // This path is the HR/Admin decision endpoint. HR is the final authority, so it may
        // approve or reject any leave that is still open — whether it is a short leave, or a
        // long one the team lead has forwarded (APPROVED_BY_TL), or a long one still PENDING.
        // The team-lead route (TeamLeadService.approve) is where the "long leave forwards to
        // HR instead of being finalised" rule lives.
        lr.setStatus(decision);
        currentEmployee().ifPresent(lr::setApprovedBy);
        LeaveRequest saved = leaveRepository.save(lr);

        // Notify the employee of HR's final decision on their leave (targeted — only they see it).
        Employee owner = saved.getEmployee();
        if (owner != null) {
            String verb = decision == LeaveRequest.Status.APPROVED ? "approved" : "rejected";
            notificationService.createFor(owner.getEmployeeId(),
                    "Your leave was " + verb + " by HR",
                    owner.getFullName() + " — " + saved.getLeaveType()
                            + " (" + saved.getFromDate() + " to " + saved.getToDate() + ")");
        }
        return toResponse(saved);
    }

    private LeaveRequest findOrThrow(Long id) {
        return leaveRepository.findByIdForBoard(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found with id: " + id));
    }

    private LeaveRequest.Status parseStatus(String raw) {
        try {
            return LeaveRequest.Status.valueOf(raw.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            throw new InvalidOperationException("Unknown status filter: " + raw);
        }
    }

    private Optional<Employee> currentEmployee() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return Optional.empty();
        String email = auth.getName();
        Optional<Employee> byUser = employeeRepository.findByUser_EmailIgnoreCase(email);
        if (byUser.isPresent()) return byUser;
        return employeeRepository.findByEmailIgnoreCase(email);
    }

    private LeaveRequestResponse toResponse(LeaveRequest lr) {
        Employee e = lr.getEmployee();
        LeaveRequestResponse dto = new LeaveRequestResponse();
        dto.setLeaveId(lr.getLeaveId());
        dto.setEmployeeId(e != null ? e.getEmployeeId() : null);
        dto.setEmployeeName(e != null ? e.getFullName() : null);
        dto.setDepartment(e != null && e.getDepartment() != null ? e.getDepartment().getName() : null);
        dto.setLeaveType(lr.getLeaveType());
        dto.setFromDate(lr.getFromDate());
        dto.setToDate(lr.getToDate());
        dto.setReason(lr.getReason());
        dto.setStatus(lr.getStatus() != null ? lr.getStatus().name() : null);
        dto.setCertificatePath(lr.getCertificatePath());
        if (lr.getFromDate() != null && lr.getToDate() != null) {
            dto.setDays(leaveDays(lr.getFromDate(), lr.getToDate()));
        }
        dto.setReviewedByName(lr.getApprovedBy() != null ? lr.getApprovedBy().getFullName() : null);
        dto.setSubmittedAt(lr.getCreatedAt());
        dto.setUpdatedAt(lr.getUpdatedAt());
        return dto;
    }
}
