package com.meganar.hrms.service;

import com.meganar.hrms.dto.*;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.EmployeeRequest;
import com.meganar.hrms.entity.LeaveRequest;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.EmployeeRequestRepository;
import com.meganar.hrms.repository.LeaveRequestRepository;
import com.meganar.hrms.repository.NotificationRepository;
import com.meganar.hrms.repository.PayrollRepository;
import com.meganar.hrms.repository.PerformanceReviewRepository;
import com.meganar.hrms.repository.TaskRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Everything the Employee self-service panel needs: "my profile", "my leave", "my
 * requests", "my tasks", "my payslips", "my reviews", "my notifications".
 *
 * Every method resolves the caller via {@link CurrentUserService} and scopes the query to
 * that employee's own id — there is no employeeId parameter anywhere in this class that a
 * client can override, unlike the HR/Admin "board" services this sits alongside.
 */
@Service
public class EmployeeSelfService {

    private static final int NOTIFICATION_LIMIT = 100;

    private final CurrentUserService currentUserService;
    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRequestRepository employeeRequestRepository;
    private final TaskRepository taskRepository;
    private final PayrollRepository payrollRepository;
    private final PerformanceReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final AttendanceService attendanceService;
    private final LeaveRequestService leaveRequestService;
    private final TeamLeadService teamLeadService;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    public EmployeeSelfService(CurrentUserService currentUserService,
                               EmployeeRepository employeeRepository,
                               LeaveRequestRepository leaveRequestRepository,
                               EmployeeRequestRepository employeeRequestRepository,
                               TaskRepository taskRepository,
                               PayrollRepository payrollRepository,
                               PerformanceReviewRepository reviewRepository,
                               NotificationRepository notificationRepository,
                               AttendanceService attendanceService,
                               LeaveRequestService leaveRequestService,
                               TeamLeadService teamLeadService,
                               FileStorageService fileStorageService,
                               NotificationService notificationService) {
        this.currentUserService = currentUserService;
        this.employeeRepository = employeeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRequestRepository = employeeRequestRepository;
        this.taskRepository = taskRepository;
        this.payrollRepository = payrollRepository;
        this.reviewRepository = reviewRepository;
        this.notificationRepository = notificationRepository;
        this.attendanceService = attendanceService;
        this.leaveRequestService = leaveRequestService;
        this.teamLeadService = teamLeadService;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    private Employee me() {
        return currentUserService.requireCurrentEmployee();
    }

    // ------------------------------------------------------------- profile

    @Transactional(readOnly = true)
    public EmployeeMeResponse getProfile() {
        return toMeResponse(me());
    }

    @Transactional
    public EmployeeMeResponse updateProfile(UpdateMyProfileRequest request) {
        Employee employee = me();
        if (request.getPhone() != null) {
            employee.setPhone(request.getPhone().isBlank() ? null : request.getPhone().trim());
        }
        return toMeResponse(employeeRepository.save(employee));
    }

    private EmployeeMeResponse toMeResponse(Employee e) {
        EmployeeMeResponse dto = new EmployeeMeResponse();
        dto.setEmployeeId(e.getEmployeeId());
        dto.setFullName(e.getFullName());
        dto.setEmail(e.getEmail());
        dto.setPhone(e.getPhone());
        dto.setDepartmentName(e.getDepartment() != null ? e.getDepartment().getName() : null);
        dto.setRoleTitle(e.getRoleTitle());
        dto.setJoiningDate(e.getJoiningDate());
        dto.setBasicSalary(e.getBasicSalary());
        dto.setStatus(e.getStatus() != null ? e.getStatus().name() : null);
        dto.setTeamLead(e.isTeamLead());
        dto.setManagerName(e.getManager() != null ? e.getManager().getFullName() : null);
        dto.setProfileImage(e.getProfileImage());
        return dto;
    }

    // ------------------------------------------------------- leave requests

    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> myLeaveRequests() {
        return leaveRequestRepository.findMine(me().getEmployeeId()).stream()
                .map(this::toLeaveResponse).toList();
    }

    @Transactional
    public LeaveRequestResponse applyLeave(MyLeaveApplyRequest request) {
        // Delegate to the shared leave service so an employee's own leave goes through the
        // SAME rules as any other: inclusive day count, the >= 5-day HR routing, and the
        // team-lead / HR notifications. (Previously this wrote the row directly, which
        // skipped all of that and left days = 0.)
        com.meganar.hrms.dto.LeaveCreateRequest req = new com.meganar.hrms.dto.LeaveCreateRequest();
        req.setEmployeeId(me().getEmployeeId());
        req.setLeaveType(request.getLeaveType());
        req.setFromDate(request.getFromDate());
        req.setToDate(request.getToDate());
        req.setReason(request.getReason());
        return leaveRequestService.create(req);
    }

    private LeaveRequestResponse toLeaveResponse(LeaveRequest lr) {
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
            dto.setDays(java.time.temporal.ChronoUnit.DAYS.between(
                    lr.getFromDate(), lr.getToDate()) + 1);
        }
        dto.setReviewedByName(lr.getApprovedBy() != null ? lr.getApprovedBy().getFullName() : null);
        dto.setSubmittedAt(lr.getCreatedAt());
        dto.setUpdatedAt(lr.getUpdatedAt());
        return dto;
    }

    // ---------------------------------------------------- requests to HR

    @Transactional(readOnly = true)
    public List<EmployeeRequestResponse> myRequests() {
        return employeeRequestRepository.findMine(me().getEmployeeId()).stream()
                .map(this::toRequestResponse).toList();
    }

    @Transactional
    public EmployeeRequestResponse createMyRequest(MyEmployeeRequestCreateRequest request) {
        return createMyRequest(request, null);
    }

    public EmployeeRequestResponse createMyRequest(MyEmployeeRequestCreateRequest request,
                                                   org.springframework.web.multipart.MultipartFile attachment) {
        EmployeeRequest r = new EmployeeRequest();
        r.setEmployee(me());
        r.setSubject(request.getSubject().trim());
        r.setRequestType(request.getRequestType().trim());
        r.setPriority(parsePriority(request.getPriority()));
        r.setStatus(EmployeeRequest.Status.IN_REVIEW);
        r.setDetails(request.getDetails());
        r.setDateNeededBy(request.getDateNeededBy());
        if (attachment != null && !attachment.isEmpty()) {
            r.setAttachmentPath(fileStorageService.storeCertificate(attachment)); // same file store
        }
        EmployeeRequest saved = employeeRequestRepository.save(r);

        // Requests are private between the employee and HR — notify HR ONLY (targeted, so
        // team leads and other employees do not see it).
        notificationService.createForEach(
                employeeRepository.findHrEmployeeIds(),
                "New request from " + me().getFullName(),
                me().getFullName() + " — " + saved.getRequestType() + ": " + saved.getSubject());

        return toRequestResponse(saved);
    }

    private EmployeeRequest.Priority parsePriority(String raw) {
        if (raw == null || raw.isBlank()) return EmployeeRequest.Priority.MEDIUM;
        try {
            return EmployeeRequest.Priority.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidOperationException("Priority must be LOW, MEDIUM or HIGH");
        }
    }

    private EmployeeRequestResponse toRequestResponse(EmployeeRequest r) {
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
        dto.setAttachmentPath(r.getAttachmentPath());
        dto.setDateNeededBy(r.getDateNeededBy());
        dto.setUpdatedAt(r.getUpdatedAt());
        dto.setHasAttachment(r.getAttachmentPath() != null && !r.getAttachmentPath().isBlank());
        dto.setReviewedByName(r.getReviewedByName());
        dto.setReviewedAt(r.getReviewedAt());
        dto.setRemarks(r.getRemarks());
        return dto;
    }

    // ---------------------------------------------------------- my tasks

    @Transactional(readOnly = true)
    public List<MyTaskResponse> myTasks() {
        return taskRepository.findByAssignee(me().getEmployeeId()).stream().map(t -> {
            MyTaskResponse dto = new MyTaskResponse();
            dto.setTaskId(t.getTaskId());
            dto.setTitle(t.getTitle());
            dto.setDescription(t.getDescription());
            dto.setProjectName(t.getProject() != null ? t.getProject().getName() : null);
            dto.setStatus(t.getStatus() != null ? t.getStatus().name() : null);
            dto.setPriority(t.getPriority() != null ? t.getPriority().name() : null);
            dto.setDueDate(t.getDueDate());
            return dto;
        }).toList();
    }

    // -------------------------------------------------------- my payslips

    @Transactional(readOnly = true)
    public List<PayrollSalaryResponse> myPayslips() {
        return payrollRepository.findMine(me().getEmployeeId()).stream().map(p -> {
            Employee e = p.getEmployee();
            return new PayrollSalaryResponse(
                    e.getEmployeeId(), e.getFullName(),
                    e.getDepartment() != null ? e.getDepartment().getName() : null,
                    p.getPayPeriod(), p.getBasicSalary(), p.getBonus(), p.getDeduction(),
                    p.getNetPay(), true);
        }).toList();
    }

    // --------------------------------------------------------- my reviews

    @Transactional(readOnly = true)
    public List<MyReviewResponse> myReviews() {
        return reviewRepository.findByEmployee(me().getEmployeeId()).stream().map(r -> {
            MyReviewResponse dto = new MyReviewResponse();
            dto.setReviewId(r.getReviewId());
            dto.setReviewCycle(r.getReviewCycle());
            dto.setRating(r.getRating());
            dto.setComments(r.getComments());
            dto.setReviewerName(r.getReviewer() != null ? r.getReviewer().getFullName() : null);
            dto.setCreatedAt(r.getCreatedAt());
            return dto;
        }).toList();
    }

    // ---------------------------------------------------- my notifications

    @Transactional(readOnly = true)
    public List<NotificationResponse> myNotifications() {
        Long employeeId = me().getEmployeeId();
        return notificationRepository.findVisibleTo(employeeId, PageRequest.of(0, NOTIFICATION_LIMIT))
                .stream()
                .map(n -> new NotificationResponse(
                        n.getNotificationId(), n.getTitle(), n.getMessage(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long myUnreadNotificationCount() {
        return notificationRepository.countUnreadVisibleTo(me().getEmployeeId());
    }

    // ---------------------------------------------------- my attendance

    /** Delegates to {@link AttendanceService}, which already scopes a non-admin caller to themself. */
    @Transactional(readOnly = true)
    public PageResponse<AttendanceResponse> myAttendanceLog(java.time.LocalDate from, java.time.LocalDate to,
                                                            String status, int page, int size) {
        return attendanceService.getLog(null, from, to, status, page, size);
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse myAttendanceSummary(java.time.LocalDate from, java.time.LocalDate to) {
        return attendanceService.getSummary(null, from, to);
    }

    /** Team messages from this employee's team lead (their manager's thread). */
    public java.util.List<com.meganar.hrms.dto.TeamMessageDtos.MessageResponse> myTeamMessages() {
        return teamLeadService.teamMessages();
    }

    /** Employee posts a reply into their team's message thread (two-way channel). */
    public com.meganar.hrms.dto.TeamMessageDtos.MessageResponse postTeamMessage(String body) {
        return teamLeadService.postTeamMessage(body);
    }

}
