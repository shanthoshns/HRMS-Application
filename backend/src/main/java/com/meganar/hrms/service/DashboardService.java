package com.meganar.hrms.service;

import com.meganar.hrms.dto.DashboardResponse;
import com.meganar.hrms.entity.Attendance;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.Applicant;
import com.meganar.hrms.entity.JobPosting;
import com.meganar.hrms.entity.LeaveRequest;
import com.meganar.hrms.repository.ApplicantRepository;
import com.meganar.hrms.repository.AttendanceRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.InterviewRepository;
import com.meganar.hrms.repository.JobPostingRepository;
import com.meganar.hrms.repository.LeaveRequestRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {

    /** How many rows the two dashboard panels show. */
    private static final int RECENT_EMPLOYEES_LIMIT = 5;
    private static final int PENDING_LEAVES_LIMIT = 5;

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final JobPostingRepository jobPostingRepository;
    private final ApplicantRepository applicantRepository;
    private final InterviewRepository interviewRepository;

    public DashboardService(EmployeeRepository employeeRepository,
                            AttendanceRepository attendanceRepository,
                            LeaveRequestRepository leaveRequestRepository,
                            JobPostingRepository jobPostingRepository,
                            ApplicantRepository applicantRepository,
                            InterviewRepository interviewRepository) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.jobPostingRepository = jobPostingRepository;
        this.applicantRepository = applicantRepository;
        this.interviewRepository = interviewRepository;
    }

    /**
     * Builds the whole dashboard payload from live PostgreSQL data.
     * Read-only transaction so every figure below comes from one consistent snapshot —
     * the cards can never disagree with the lists underneath them.
     */
    @Transactional(readOnly = true)
    public DashboardResponse getSummary() {
        LocalDate today = LocalDate.now();

        DashboardResponse.Stats stats = new DashboardResponse.Stats(
                employeeRepository.countByStatusNot(Employee.Status.INACTIVE),
                attendanceRepository.countByDateAndStatus(today, Attendance.Status.PRESENT),
                // "On Leave" reflects who is marked ON_LEAVE on today's attendance sheet, so
                // this card always agrees with the Attendance summary. (It intentionally
                // counts marked attendance, not approved leave requests — those can differ
                // when someone is marked on leave without a formal request, or vice versa.)
                attendanceRepository.countByDateAndStatus(today, Attendance.Status.ON_LEAVE),
                leaveRequestRepository.countByStatus(LeaveRequest.Status.PENDING)
        );

        List<DashboardResponse.RecentEmployee> recent =
                employeeRepository.findRecent(PageRequest.of(0, RECENT_EMPLOYEES_LIMIT)).stream()
                        .map(this::toRecentEmployee)
                        .toList();

        List<DashboardResponse.PendingLeave> pending =
                leaveRequestRepository.findByStatusOrderByNewest(
                                LeaveRequest.Status.PENDING,
                                PageRequest.of(0, PENDING_LEAVES_LIMIT))
                        .stream()
                        .map(this::toPendingLeave)
                        .toList();

        DashboardResponse.Recruitment recruitment = new DashboardResponse.Recruitment(
                jobPostingRepository.countByStatus(JobPosting.Status.OPEN),
                applicantRepository.count(),
                interviewRepository.count(),
                applicantRepository.countByStage(Applicant.Stage.OFFER),
                applicantRepository.countByStage(Applicant.Stage.HIRED)
        );

        return new DashboardResponse(stats, recruitment, recent, pending, currentVersion());
    }

    /**
     * Cheap fingerprint of the tables the dashboard depends on. The frontend polls this
     * and only refetches the full summary when the value changes.
     */
    @Transactional(readOnly = true)
    public String currentVersion() {
        String fingerprint = employeeRepository.findDashboardFingerprint();
        return fingerprint != null ? fingerprint : "";
    }

    private DashboardResponse.RecentEmployee toRecentEmployee(Employee e) {
        return new DashboardResponse.RecentEmployee(
                e.getEmployeeId(),
                e.getFullName(),
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                e.getRoleTitle(),
                e.getStatus() != null ? e.getStatus().name() : null,
                e.getJoiningDate()
        );
    }

    private DashboardResponse.PendingLeave toPendingLeave(LeaveRequest lr) {
        Employee e = lr.getEmployee();
        return new DashboardResponse.PendingLeave(
                lr.getLeaveId(),
                e != null ? e.getEmployeeId() : null,
                e != null ? e.getFullName() : null,
                lr.getLeaveType(),
                lr.getFromDate(),
                lr.getToDate(),
                lr.getReason(),
                lr.getStatus() != null ? lr.getStatus().name() : null
        );
    }
}
