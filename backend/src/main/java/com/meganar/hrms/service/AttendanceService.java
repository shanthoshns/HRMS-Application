package com.meganar.hrms.service;

import com.meganar.hrms.dto.AttendanceMarkRequest;
import com.meganar.hrms.dto.AttendanceResponse;
import com.meganar.hrms.dto.AttendanceSummaryResponse;
import com.meganar.hrms.dto.PageResponse;
import com.meganar.hrms.entity.Attendance;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.AttendanceRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AttendanceService {

    private static final int MAX_PAGE_SIZE = 200;
    private static final long MINUTES_PER_DAY = 24 * 60L;

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final CurrentUserService currentUserService;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             EmployeeRepository employeeRepository,
                             CurrentUserService currentUserService) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
        this.currentUserService = currentUserService;
    }

    /**
     * Employee IDs the caller may see in attendance history.
     *
     * ADMIN/HR get {@code null} (no restriction — the whole company). A TEAM_LEAD/MANAGER
     * gets their own id plus their direct reports, so a lead sees exactly their team and
     * nothing else. Enforced here, server-side, so it cannot be bypassed by calling the
     * endpoint directly with different parameters.
     */
    private java.util.Set<Long> historyScopeIds() {
        if (currentUserService.hasRole("ADMIN") || currentUserService.hasRole("HR")) {
            return null; // unrestricted
        }
        Employee me = currentUserService.requireCurrentEmployee();
        java.util.Set<Long> ids = new java.util.HashSet<>();
        ids.add(me.getEmployeeId());
        employeeRepository.findTeamOf(me.getEmployeeId())
                .forEach(member -> ids.add(member.getEmployeeId()));
        return ids;
    }

    /** Ensures a TL-supplied employeeId filter stays inside their own team. */
    private void assertWithinScope(Long employeeId, java.util.Set<Long> scope) {
        if (scope != null && employeeId != null && !scope.contains(employeeId)) {
            throw new InvalidOperationException(
                    "You can only view attendance for members of your own team.");
        }
    }

    // ------------------------------------------------------ check in / out

    /**
     * Stamps check-in for the logged-in employee on the given day.
     *
     * Re-checking in is refused rather than silently overwriting — the first stamp of the
     * day is the one that matters, and quietly moving it would corrupt the hours total.
     */
    @Transactional
    public AttendanceResponse checkIn(LocalDate date) {
        Employee me = currentEmployee();
        LocalDate day = date != null ? date : LocalDate.now();

        Attendance attendance = attendanceRepository
                .findByEmployee_EmployeeIdAndAttendanceDate(me.getEmployeeId(), day)
                .orElseGet(() -> newRecord(me, day));

        if (attendance.getCheckIn() != null) {
            throw new InvalidOperationException(
                    "You already checked in at " + attendance.getCheckIn().truncatedTo(ChronoUnit.MINUTES));
        }

        attendance.setCheckIn(LocalTime.now().truncatedTo(ChronoUnit.SECONDS));
        attendance.setStatus(Attendance.Status.PRESENT);

        return toResponse(attendanceRepository.save(attendance));
    }

    /** Stamps check-out. Requires an existing check-in on the same day. */
    @Transactional
    public AttendanceResponse checkOut(LocalDate date) {
        Employee me = currentEmployee();
        LocalDate day = date != null ? date : LocalDate.now();

        Attendance attendance = attendanceRepository
                .findByEmployee_EmployeeIdAndAttendanceDate(me.getEmployeeId(), day)
                .orElseThrow(() -> new InvalidOperationException("You have not checked in today"));

        if (attendance.getCheckIn() == null) {
            throw new InvalidOperationException("You have not checked in today");
        }
        if (attendance.getCheckOut() != null) {
            throw new InvalidOperationException(
                    "You already checked out at " + attendance.getCheckOut().truncatedTo(ChronoUnit.MINUTES));
        }

        attendance.setCheckOut(LocalTime.now().truncatedTo(ChronoUnit.SECONDS));
        return toResponse(attendanceRepository.save(attendance));
    }

    /** The logged-in employee's own record for a day, or null if nothing is stamped yet. */
    @Transactional(readOnly = true)
    public AttendanceResponse getMyRecord(LocalDate date) {
        Employee me = currentEmployee();
        LocalDate day = date != null ? date : LocalDate.now();

        return attendanceRepository
                .findByEmployee_EmployeeIdAndAttendanceDate(me.getEmployeeId(), day)
                .map(this::toResponse)
                .orElseGet(() -> {
                    AttendanceResponse empty = baseResponse(me);
                    empty.setAttendanceDate(day);
                    empty.setStatus(null);
                    return empty;
                });
    }

    // ---------------------------------------------------------- daily grid

    /**
     * One row per active employee for the given day: the saved record if there is one,
     * otherwise an unsaved row proposing PRESENT (attendanceId stays null so the UI can
     * tell "not yet marked" from "marked present").
     */
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getDailyRoster(LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now();

        Map<Long, Attendance> saved = new HashMap<>();
        for (Attendance a : attendanceRepository.findAllForDate(day)) {
            saved.put(a.getEmployee().getEmployeeId(), a);
        }

        List<AttendanceResponse> roster = new ArrayList<>();
        for (Employee e : employeeRepository.findAllForLookup()) {
            if (e.getStatus() == Employee.Status.INACTIVE) continue;

            Attendance existing = saved.get(e.getEmployeeId());
            if (existing != null) {
                roster.add(toResponse(existing));
            } else {
                AttendanceResponse proposed = baseResponse(e);
                proposed.setAttendanceDate(day);
                proposed.setStatus(Attendance.Status.PRESENT.name());
                roster.add(proposed);
            }
        }
        return roster;
    }

    /**
     * Bulk save of the daily grid. Upserts one row per employee, which respects the
     * UNIQUE (employee_id, attendance_date) constraint on re-save.
     */
    @Transactional
    public List<AttendanceResponse> mark(AttendanceMarkRequest request) {
        LocalDate day = request.getDate() != null ? request.getDate() : LocalDate.now();

        for (AttendanceMarkRequest.Entry entry : request.getEntries()) {
            Employee employee = employeeRepository.findById(entry.getEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Employee not found with id: " + entry.getEmployeeId()));

            Attendance attendance = attendanceRepository
                    .findByEmployee_EmployeeIdAndAttendanceDate(employee.getEmployeeId(), day)
                    .orElseGet(() -> newRecord(employee, day));

            Attendance.Status status = parseStatus(entry.getStatus());
            attendance.setStatus(status);

            // Times sent explicitly win; otherwise keep whatever check-in/out already recorded.
            if (entry.getCheckIn() != null) attendance.setCheckIn(entry.getCheckIn());
            if (entry.getCheckOut() != null) attendance.setCheckOut(entry.getCheckOut());

            // Absent or on leave means no hours worked — clear any stale stamps.
            if (status == Attendance.Status.ABSENT || status == Attendance.Status.ON_LEAVE) {
                attendance.setCheckIn(null);
                attendance.setCheckOut(null);
            }

            attendanceRepository.save(attendance);
        }

        return getDailyRoster(day);
    }

    // ----------------------------------------------------- log and history

    /** Paged attendance log with optional employee, date-range and status filters. */
    @Transactional(readOnly = true)
    public PageResponse<AttendanceResponse> getLog(Long employeeId, LocalDate from, LocalDate to,
                                                   String status, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "attendanceDate").and(Sort.by(Sort.Direction.DESC, "attendanceId")));

        java.util.Set<Long> scope = historyScopeIds();
        assertWithinScope(employeeId, scope);

        Page<Attendance> result;
        if (scope == null) {
            result = attendanceRepository.searchLog(
                    employeeId, from, to, parseNullableStatus(status), pageable);
        } else if (scope.isEmpty()) {
            result = Page.empty(pageable);
        } else {
            result = attendanceRepository.searchLogForTeam(
                    scope, employeeId, from, to, parseNullableStatus(status), pageable);
        }

        return PageResponse.from(result, this::toResponse);
    }

    /**
     * Aggregated history for one employee, or the whole company when employeeId is null.
     * Defaults to the last 30 days.
     */
    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getSummary(Long employeeId, LocalDate from, LocalDate to) {
        LocalDate toDate = to != null ? to : LocalDate.now();
        LocalDate fromDate = from != null ? from : toDate.minusDays(29);

        java.util.Set<Long> scope = historyScopeIds();
        assertWithinScope(employeeId, scope);

        List<Attendance> records;
        if (scope == null) {
            records = attendanceRepository.findForSummary(employeeId, fromDate, toDate);
        } else if (scope.isEmpty()) {
            records = java.util.Collections.emptyList();
        } else {
            records = attendanceRepository.findForSummaryForTeam(scope, employeeId, fromDate, toDate);
        }

        AttendanceSummaryResponse summary = new AttendanceSummaryResponse();
        summary.setFromDate(fromDate);
        summary.setToDate(toDate);
        summary.setTotalRecords(records.size());

        if (employeeId != null) {
            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + employeeId));
            summary.setEmployeeId(employee.getEmployeeId());
            summary.setEmployeeName(employee.getFullName());
        }

        long totalMinutes = 0;
        long countedForHours = 0;

        for (Attendance a : records) {
            switch (a.getStatus()) {
                case PRESENT -> summary.setPresentDays(summary.getPresentDays() + 1);
                case ABSENT -> summary.setAbsentDays(summary.getAbsentDays() + 1);
                case HALF_DAY -> summary.setHalfDays(summary.getHalfDays() + 1);
                case ON_LEAVE -> summary.setOnLeaveDays(summary.getOnLeaveDays() + 1);
            }

            Long worked = workedMinutes(a.getCheckIn(), a.getCheckOut());
            if (worked != null) {
                totalMinutes += worked;
                countedForHours++;
            }
        }

        summary.setTotalWorkedMinutes(totalMinutes);
        summary.setTotalWorkedHours(formatMinutes(totalMinutes));
        summary.setAverageWorkedHours(
                countedForHours > 0 ? formatMinutes(totalMinutes / countedForHours) : "0h 0m");

        long attended = summary.getPresentDays() + summary.getHalfDays();
        summary.setAttendancePercentage(
                records.isEmpty() ? 0 : (int) Math.round((attended * 100.0) / records.size()));

        return summary;
    }

    // ------------------------------------------------- working hours logic

    /**
     * Minutes between check-in and check-out, or null if either is missing.
     *
     * A check-out earlier than the check-in is treated as an overnight shift and rolled
     * over the midnight boundary, rather than producing a negative total.
     */
    public static Long workedMinutes(LocalTime checkIn, LocalTime checkOut) {
        if (checkIn == null || checkOut == null) return null;

        long minutes = Duration.between(checkIn, checkOut).toMinutes();
        if (minutes < 0) minutes += MINUTES_PER_DAY;
        return minutes;
    }

    /** 510 -> "8h 30m". */
    public static String formatMinutes(Long minutes) {
        if (minutes == null) return null;
        return (minutes / 60) + "h " + (minutes % 60) + "m";
    }

    // ------------------------------------------------------------ internals

    /**
     * The employee behind the logged-in account. Matched on the linked user account first,
     * then by matching email — the sample data links the two that way.
     */
    private Employee currentEmployee() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new InvalidOperationException("Not authenticated");
        }
        String email = auth.getName();

        Optional<Employee> byUser = employeeRepository.findByUser_EmailIgnoreCase(email);
        if (byUser.isPresent()) return byUser.get();

        return employeeRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new InvalidOperationException(
                        "No employee profile is linked to " + email
                                + ". Check-in is only available to accounts with an employee record."));
    }

    private Attendance newRecord(Employee employee, LocalDate day) {
        Attendance attendance = new Attendance();
        attendance.setEmployee(employee);
        attendance.setAttendanceDate(day);
        attendance.setStatus(Attendance.Status.PRESENT);
        return attendance;
    }

    private Attendance.Status parseStatus(String raw) {
        try {
            return Attendance.Status.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new InvalidOperationException("Unknown attendance status: " + raw);
        }
    }

    private Attendance.Status parseNullableStatus(String raw) {
        return (raw == null || raw.isBlank()) ? null : parseStatus(raw);
    }

    private AttendanceResponse baseResponse(Employee e) {
        AttendanceResponse dto = new AttendanceResponse();
        dto.setEmployeeId(e.getEmployeeId());
        dto.setEmployeeName(e.getFullName());
        dto.setRoleTitle(e.getRoleTitle());
        dto.setDepartmentName(e.getDepartment() != null ? e.getDepartment().getName() : null);
        return dto;
    }

    private AttendanceResponse toResponse(Attendance a) {
        AttendanceResponse dto = baseResponse(a.getEmployee());
        dto.setAttendanceId(a.getAttendanceId());
        dto.setAttendanceDate(a.getAttendanceDate());
        dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
        dto.setCheckIn(a.getCheckIn());
        dto.setCheckOut(a.getCheckOut());

        Long minutes = workedMinutes(a.getCheckIn(), a.getCheckOut());
        dto.setWorkedMinutes(minutes);
        dto.setWorkedHours(formatMinutes(minutes));
        return dto;
    }
}
