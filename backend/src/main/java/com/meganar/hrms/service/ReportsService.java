package com.meganar.hrms.service;

import com.meganar.hrms.dto.ReportsResponse;
import com.meganar.hrms.entity.Attendance;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.repository.AttendanceRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportsService {

    private static final BigDecimal BONUS_RATE = new BigDecimal("0.10");
    private static final BigDecimal PF_RATE = new BigDecimal("0.12");
    private static final int TREND_MONTHS = 5;
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM");

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;

    public ReportsService(EmployeeRepository employeeRepository,
                          AttendanceRepository attendanceRepository) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
    }

    /**
     * Reports figures, all derived from the same employees/attendance tables the rest of
     * the app writes to — so an employee added on the Employees screen is counted here
     * on the next load without any extra wiring.
     */
    @Transactional(readOnly = true)
    public ReportsResponse getSummary() {
        LocalDate today = LocalDate.now();
        ReportsResponse response = new ReportsResponse();

        response.setTotalHeadcount(employeeRepository.countByStatusNot(Employee.Status.INACTIVE));
        response.setPresentToday(attendanceRepository.countByDateAndStatus(today, Attendance.Status.PRESENT));
        response.setAbsentToday(attendanceRepository.countByDateAndStatus(today, Attendance.Status.ABSENT));
        response.setTotalAttendanceRecords(attendanceRepository.count());

        // Department headcount — departments with nobody in them still show, at zero.
        List<ReportsResponse.NamedCount> byDepartment =
                employeeRepository.countHeadcountByDepartment(Employee.Status.INACTIVE).stream()
                        .map(row -> new ReportsResponse.NamedCount(
                                (String) row[0],
                                ((Number) row[1]).longValue()))
                        .toList();
        response.setDepartmentHeadcount(byDepartment);

        // Salary totals across the active roster.
        List<Employee> roster = employeeRepository.findAllForLookup().stream()
                .filter(e -> e.getStatus() != Employee.Status.INACTIVE)
                .toList();

        BigDecimal gross = roster.stream()
                .map(e -> e.getBasicSalary() != null ? e.getBasicSalary() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal net = gross
                .add(gross.multiply(BONUS_RATE))
                .subtract(gross.multiply(PF_RATE))
                .setScale(2, RoundingMode.HALF_UP);

        response.setTotalGross(gross.setScale(2, RoundingMode.HALF_UP));
        response.setTotalNet(net);
        response.setPayrollEmployeeCount(roster.size());

        response.setMonthlyAttendanceTrend(buildTrend(today));
        return response;
    }

    /**
     * Present-count per month for the last {@value TREND_MONTHS} months.
     * Months with no attendance rows are emitted as zero so the chart keeps a stable
     * number of bars instead of collapsing.
     */
    private List<ReportsResponse.NamedCount> buildTrend(LocalDate today) {
        YearMonth start = YearMonth.from(today).minusMonths(TREND_MONTHS - 1L);

        Map<String, Long> counts = new LinkedHashMap<>();
        for (Object[] row : attendanceRepository.countPresentByMonthSince(start.atDay(1))) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }

        List<ReportsResponse.NamedCount> trend = new ArrayList<>();
        for (int i = 0; i < TREND_MONTHS; i++) {
            YearMonth month = start.plusMonths(i);
            trend.add(new ReportsResponse.NamedCount(
                    month.atDay(1).format(MONTH_LABEL),
                    counts.getOrDefault(month.toString(), 0L)));
        }
        return trend;
    }
}
