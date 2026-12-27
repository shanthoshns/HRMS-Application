package com.meganar.hrms.service;

import com.meganar.hrms.dto.TimesheetDtos.TimesheetRow;
import com.meganar.hrms.dto.TimesheetDtos.TimesheetWeek;
import com.meganar.hrms.entity.Attendance;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.TimesheetApproval;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.repository.AttendanceRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.TimesheetApprovalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Weekly timesheets for a team lead's team.
 *
 * Hours are DERIVED from the attendance table (check-in / check-out) rather than typed in
 * by employees — this system has no employee logins, and deriving them means a timesheet
 * can never contradict attendance. Only the lead's approve/reject decision is persisted.
 */
@Service
public class TimesheetService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final TimesheetApprovalRepository approvalRepository;
    private final CurrentUserService currentUserService;

    public TimesheetService(EmployeeRepository employeeRepository,
                            AttendanceRepository attendanceRepository,
                            TimesheetApprovalRepository approvalRepository,
                            CurrentUserService currentUserService) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.approvalRepository = approvalRepository;
        this.currentUserService = currentUserService;
    }

    /**
     * The team's timesheets for the week containing {@code anyDayInWeek}
     * (defaults to this week). Weeks always run Monday→Sunday.
     */
    @Transactional(readOnly = true)
    public TimesheetWeek week(LocalDate anyDayInWeek, Long managerIdOrNull) {
        LocalDate weekStart = mondayOf(anyDayInWeek != null ? anyDayInWeek : LocalDate.now());
        LocalDate weekEnd = weekStart.plusDays(6);

        Long managerId = resolveManager(managerIdOrNull);
        List<Employee> team = employeeRepository.findTeamOf(managerId);

        if (team.isEmpty()) {
            return new TimesheetWeek(weekStart, weekEnd, List.of());
        }

        List<Long> ids = team.stream().map(Employee::getEmployeeId).toList();

        // employeeId -> (date -> worked hours)
        Map<Long, Map<LocalDate, Double>> hours = new HashMap<>();
        for (Attendance a : attendanceRepository.findForEmployeesBetween(ids, weekStart, weekEnd)) {
            Long empId = a.getEmployee().getEmployeeId();
            Long minutes = AttendanceService.workedMinutes(a.getCheckIn(), a.getCheckOut());
            if (minutes == null) continue;
            hours.computeIfAbsent(empId, k -> new HashMap<>())
                 .merge(a.getAttendanceDate(), minutes / 60.0, Double::sum);
        }

        Map<Long, TimesheetApproval> decisions = new HashMap<>();
        for (TimesheetApproval ap : approvalRepository.findByWeekStart(weekStart)) {
            decisions.put(ap.getEmployee().getEmployeeId(), ap);
        }

        List<TimesheetRow> rows = new ArrayList<>();
        for (Employee e : team) {
            Map<LocalDate, Double> perDay = hours.getOrDefault(e.getEmployeeId(), Map.of());

            List<Double> daily = new ArrayList<>(7);
            double total = 0;
            for (int i = 0; i < 7; i++) {
                double h = round1(perDay.getOrDefault(weekStart.plusDays(i), 0.0));
                daily.add(h);
                total += h;
            }

            TimesheetApproval decision = decisions.get(e.getEmployeeId());

            TimesheetRow row = new TimesheetRow();
            row.setEmployeeId(e.getEmployeeId());
            row.setEmployeeName(e.getFullName());
            row.setRoleTitle(e.getRoleTitle());
            row.setWeekStart(weekStart);
            row.setDailyHours(daily);
            row.setTotalHours(round1(total));
            row.setStatus(decision != null ? decision.getStatus().name()
                                           : TimesheetApproval.Status.PENDING.name());
            row.setReviewedByName(decision != null && decision.getReviewedBy() != null
                    ? decision.getReviewedBy().getFullName() : null);
            row.setRemarks(decision != null ? decision.getRemarks() : null);
            rows.add(row);
        }

        return new TimesheetWeek(weekStart, weekEnd, rows);
    }

    @Transactional
    public TimesheetRow approve(Long employeeId, LocalDate anyDayInWeek, String remarks) {
        return decide(employeeId, anyDayInWeek, TimesheetApproval.Status.APPROVED, remarks);
    }

    @Transactional
    public TimesheetRow reject(Long employeeId, LocalDate anyDayInWeek, String remarks) {
        return decide(employeeId, anyDayInWeek, TimesheetApproval.Status.REJECTED, remarks);
    }

    // -------------------------------------------------------------- internals

    private TimesheetRow decide(Long employeeId, LocalDate anyDayInWeek,
                                TimesheetApproval.Status status, String remarks) {
        Employee me = currentUserService.requireCurrentEmployee();
        LocalDate weekStart = mondayOf(anyDayInWeek != null ? anyDayInWeek : LocalDate.now());

        Employee subject = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new InvalidOperationException("Employee not found"));

        boolean oversight = currentUserService.hasRole("ADMIN") || currentUserService.hasRole("HR");
        if (!oversight && (subject.getManager() == null
                || !me.getEmployeeId().equals(subject.getManager().getEmployeeId()))) {
            throw new InvalidOperationException(subject.getFullName() + " is not on your team");
        }

        // Upsert — respects the UNIQUE (employee_id, week_start) constraint.
        TimesheetApproval ap = approvalRepository
                .findByEmployee_EmployeeIdAndWeekStart(employeeId, weekStart)
                .orElseGet(() -> {
                    TimesheetApproval fresh = new TimesheetApproval();
                    fresh.setEmployee(subject);
                    fresh.setWeekStart(weekStart);
                    return fresh;
                });

        ap.setStatus(status);
        ap.setReviewedBy(me);
        ap.setReviewedAt(LocalDateTime.now());
        ap.setRemarks(remarks);
        approvalRepository.save(ap);

        return week(weekStart, null).getRows().stream()
                .filter(r -> employeeId.equals(r.getEmployeeId()))
                .findFirst()
                .orElseThrow(() -> new InvalidOperationException("Timesheet not found after saving"));
    }

    private Long resolveManager(Long requested) {
        if (requested != null
                && (currentUserService.hasRole("ADMIN") || currentUserService.hasRole("HR"))) {
            return requested;
        }
        return currentUserService.requireCurrentEmployee().getEmployeeId();
    }

    private LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
