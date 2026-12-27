package com.meganar.hrms.service;

import com.meganar.hrms.dto.LeaveRequestResponse;
import com.meganar.hrms.dto.TeamLeadDashboardResponse;
import com.meganar.hrms.entity.Attendance;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.LeaveRequest;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.AttendanceRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Team Lead module — everything scoped to the signed-in lead's own team.
 *
 * All reads and writes go through the SAME hrms_db tables the HR/Admin site uses, so a
 * decision made here is immediately visible to HR. There is no separate TL database.
 */
@Service
public class TeamLeadService {

    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRepository;
    private final AttendanceRepository attendanceRepository;
    private final CurrentUserService currentUserService;
    private final TeamService teamService;
    private final NotificationService notificationService;
    private final com.meganar.hrms.repository.TeamMessageRepository teamMessageRepository;

    public TeamLeadService(EmployeeRepository employeeRepository,
                           LeaveRequestRepository leaveRepository,
                           AttendanceRepository attendanceRepository,
                           CurrentUserService currentUserService,
                           TeamService teamService,
                           NotificationService notificationService,
                           com.meganar.hrms.repository.TeamMessageRepository teamMessageRepository) {
        this.employeeRepository = employeeRepository;
        this.leaveRepository = leaveRepository;
        this.attendanceRepository = attendanceRepository;
        this.currentUserService = currentUserService;
        this.teamService = teamService;
        this.notificationService = notificationService;
        this.teamMessageRepository = teamMessageRepository;
    }

    // --------------------------------------------------------- team messages

    /**
     * A team lead posts a message to their own team. The message is filed under the lead's
     * employee id, which is how the team resolves it on read.
     */
    @org.springframework.transaction.annotation.Transactional
    public com.meganar.hrms.dto.TeamMessageDtos.MessageResponse postTeamMessage(String body) {
        Employee me = currentUserService.requireCurrentEmployee();

        // File the message under the THREAD OWNER (the team lead), not the sender. A team
        // member posting a reply must land in their manager's thread so the lead and the
        // rest of the team see it — same thread the whole team reads. A lead posts to their
        // own thread. This makes the channel two-way (TL <-> team members).
        Long threadOwner = (me.getManager() != null)
                ? me.getManager().getEmployeeId()
                : me.getEmployeeId();

        com.meganar.hrms.entity.TeamMessage msg = new com.meganar.hrms.entity.TeamMessage();
        msg.setManagerId(threadOwner);
        msg.setSender(me);
        msg.setSenderName(me.getFullName());
        msg.setBody(body.trim());
        com.meganar.hrms.entity.TeamMessage saved = teamMessageRepository.save(msg);
        return toMessageResponse(saved);
    }

    /**
     * Messages visible to the caller.
     *   - A team lead sees the thread they own (their own employee id).
     *   - A team member sees the thread of their manager.
     * Anyone with no manager and no team sees an empty list.
     */
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public java.util.List<com.meganar.hrms.dto.TeamMessageDtos.MessageResponse> teamMessages() {
        Employee me = currentUserService.requireCurrentEmployee();
        Long threadOwner = (me.getManager() != null)
                ? me.getManager().getEmployeeId()   // a member reads their lead's thread
                : me.getEmployeeId();               // a lead reads their own thread
        return teamMessageRepository.findByManagerIdOrderByCreatedAtDesc(threadOwner).stream()
                .map(this::toMessageResponse)
                .toList();
    }

    private com.meganar.hrms.dto.TeamMessageDtos.MessageResponse toMessageResponse(
            com.meganar.hrms.entity.TeamMessage m) {
        return new com.meganar.hrms.dto.TeamMessageDtos.MessageResponse(
                m.getMessageId(), m.getSenderName(), m.getBody(), m.getCreatedAt());
    }

    // ------------------------------------------------------------- dashboard

    @Transactional(readOnly = true)
    public TeamLeadDashboardResponse dashboard() {
        return dashboardFor(null);
    }

    /**
     * Dashboard for a specific lead. Passing null means "the signed-in lead".
     * HR/Admin use the explicit id for oversight; a lead may only view their own.
     */
    @Transactional(readOnly = true)
    public TeamLeadDashboardResponse dashboardFor(Long managerId) {
        Long myId;
        if (managerId != null) {
            if (!currentUserService.hasRole("ADMIN") && !currentUserService.hasRole("HR")) {
                Employee me = currentUserService.requireCurrentEmployee();
                if (!me.getEmployeeId().equals(managerId)) {
                    throw new InvalidOperationException("You can only view your own team");
                }
            }
            myId = managerId;
        } else {
            myId = currentUserService.requireCurrentEmployee().getEmployeeId();
        }
        LocalDate today = LocalDate.now();

        List<Employee> team = employeeRepository.findTeamOf(myId);

        long presentToday = team.stream()
                .filter(m -> attendanceRepository
                        .findByEmployee_EmployeeIdAndAttendanceDate(m.getEmployeeId(), today)
                        .map(a -> a.getStatus() == Attendance.Status.PRESENT)
                        .orElse(false))
                .count();

        long onLeaveToday = team.stream()
                .filter(m -> m.getStatus() == Employee.Status.ON_LEAVE)
                .count();

        long pending = leaveRepository.countTeamLeavesByStatus(myId, LeaveRequest.Status.PENDING);

        return new TeamLeadDashboardResponse(
                team.size(), presentToday, onLeaveToday, pending, teamService.teamOf(myId));
    }

    // ---------------------------------------------------------- team leaves

    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> teamLeaves() {
        Employee me = currentUserService.requireCurrentEmployee();
        return leaveRepository.findTeamLeaves(me.getEmployeeId()).stream()
                .map(this::toLeaveResponse)
                .toList();
    }

    /** TL approves outright. */
    @Transactional
    /**
     * Team lead approves a leave — allowed only for short leaves (< 5 days). A long leave
     * (>= 5 days) must go to HR, so the lead cannot approve it; they use Move to HR instead.
     */
    public LeaveRequestResponse approve(Long leaveId) {
        LeaveRequest lr = leaveRepository.findByIdForBoard(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));
        boolean longLeave = LeaveRequestService.leaveDays(lr.getFromDate(), lr.getToDate())
                >= LeaveRequestService.HR_THRESHOLD_DAYS;
        if (longLeave) {
            throw new InvalidOperationException(
                    "This leave is " + LeaveRequestService.HR_THRESHOLD_DAYS
                            + " days or longer and must go to HR. Use 'Move to HR'.");
        }
        return decide(leaveId, LeaveRequest.Status.APPROVED, "Leave approved by team lead");
    }

    @Transactional
    public LeaveRequestResponse reject(Long leaveId) {
        return decide(leaveId, LeaveRequest.Status.REJECTED, "Leave rejected by team lead");
    }

    /**
     * "Move to HR" — the lead endorses the request but leaves the final call to HR.
     * Sets APPROVED_BY_TL, which the HR Leave Requests screen already renders as
     * "Approved by TL" and can then finalise.
     */
    @Transactional
    public LeaveRequestResponse moveToHr(Long leaveId) {
        return decide(leaveId, LeaveRequest.Status.APPROVED_BY_TL,
                "Leave escalated to HR by team lead");
    }

    // ------------------------------------------------------------- internals

    private LeaveRequestResponse decide(Long leaveId, LeaveRequest.Status decision, String note) {
        Employee me = currentUserService.requireCurrentEmployee();

        LeaveRequest lr = leaveRepository.findByIdForBoard(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));

        // A lead may only act on their own team's requests.
        Employee owner = lr.getEmployee();
        if (owner == null || owner.getManager() == null
                || !me.getEmployeeId().equals(owner.getManager().getEmployeeId())) {
            throw new InvalidOperationException("This request does not belong to your team");
        }
        if (lr.getStatus() == LeaveRequest.Status.APPROVED
                || lr.getStatus() == LeaveRequest.Status.REJECTED) {
            throw new InvalidOperationException(
                    "This request was already " + lr.getStatus().name().toLowerCase());
        }

        lr.setStatus(decision);
        lr.setApprovedBy(me);
        LeaveRequest saved = leaveRepository.save(lr);

        String detail = owner.getFullName()
                + " — " + lr.getLeaveType() + " (" + lr.getFromDate() + " to " + lr.getToDate() + ")";
        if (decision == LeaveRequest.Status.APPROVED_BY_TL) {
            // Forwarded to HR — notify HR (targeted), not the employee or other teams.
            notificationService.createForEach(
                    employeeRepository.findHrEmployeeIds(), note, detail);
        } else {
            // Approved / rejected outright — notify the employee about THEIR own leave only.
            notificationService.createFor(owner.getEmployeeId(), note, detail);
        }

        return toLeaveResponse(saved);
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
}
