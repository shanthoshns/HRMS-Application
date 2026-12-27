package com.meganar.hrms.service;

import com.meganar.hrms.dto.PayrollSalaryResponse;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.Payroll;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.PayrollRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PayrollService {

    /** Performance bonus: 10% of basic. */
    private static final BigDecimal BONUS_RATE = new BigDecimal("0.10");
    /** PF deduction: 12% of basic. */
    private static final BigDecimal PF_RATE = new BigDecimal("0.12");

    private final EmployeeRepository employeeRepository;
    private final PayrollRepository payrollRepository;

    public PayrollService(EmployeeRepository employeeRepository, PayrollRepository payrollRepository) {
        this.employeeRepository = employeeRepository;
        this.payrollRepository = payrollRepository;
    }

    /**
     * Salary rows for a pay period.
     *
     * The employee list is the source of truth: every non-inactive employee gets a row,
     * so somebody added on the Employees screen appears here immediately. If payroll has
     * already been generated for that period the persisted figures win; otherwise the row
     * is a calculated preview off the employee's current basic salary.
     */
    @Transactional(readOnly = true)
    public List<PayrollSalaryResponse> getSalaries(String period) {
        String payPeriod = normalisePeriod(period);

        Map<Long, Payroll> generated = payrollRepository.findByPayPeriod(payPeriod).stream()
                .collect(Collectors.toMap(p -> p.getEmployee().getEmployeeId(), Function.identity()));

        return employeeRepository.findAllForLookup().stream()
                .filter(e -> e.getStatus() != Employee.Status.INACTIVE)
                .map(e -> {
                    Payroll existing = generated.get(e.getEmployeeId());
                    return existing != null
                            ? toResponse(e, existing)
                            : preview(e, payPeriod);
                })
                .toList();
    }

    /**
     * Persists a payroll row per active employee for the period.
     * Re-running is safe: existing rows for the period are refreshed rather than duplicated,
     * which also respects the UNIQUE (employee_id, pay_period) constraint.
     */
    @Transactional
    public List<PayrollSalaryResponse> generate(String period) {
        String payPeriod = normalisePeriod(period);

        for (Employee e : employeeRepository.findAllForLookup()) {
            if (e.getStatus() == Employee.Status.INACTIVE) continue;

            BigDecimal basic = nz(e.getBasicSalary());
            BigDecimal bonus = scale(basic.multiply(BONUS_RATE));
            BigDecimal deduction = scale(basic.multiply(PF_RATE));

            Payroll payroll = payrollRepository
                    .findByEmployee_EmployeeIdAndPayPeriod(e.getEmployeeId(), payPeriod)
                    .orElseGet(Payroll::new);

            payroll.setEmployee(e);
            payroll.setPayPeriod(payPeriod);
            payroll.setBasicSalary(basic);
            payroll.setBonus(bonus);
            payroll.setDeduction(deduction);
            payroll.setNetPay(basic.add(bonus).subtract(deduction));

            payrollRepository.save(payroll);
        }

        return getSalaries(payPeriod);
    }

    // ------------------------------------------------------------- internals

    private PayrollSalaryResponse preview(Employee e, String payPeriod) {
        BigDecimal basic = nz(e.getBasicSalary());
        BigDecimal bonus = scale(basic.multiply(BONUS_RATE));
        BigDecimal deduction = scale(basic.multiply(PF_RATE));

        return new PayrollSalaryResponse(
                e.getEmployeeId(),
                e.getFullName(),
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                payPeriod,
                basic,
                bonus,
                deduction,
                basic.add(bonus).subtract(deduction),
                false);
    }

    private PayrollSalaryResponse toResponse(Employee e, Payroll p) {
        return new PayrollSalaryResponse(
                e.getEmployeeId(),
                e.getFullName(),
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                p.getPayPeriod(),
                p.getBasicSalary(),
                p.getBonus(),
                p.getDeduction(),
                p.getNetPay(),
                true);
    }

    /** Defaults to the current month; pay periods are stored as 'YYYY-MM'. */
    private String normalisePeriod(String period) {
        if (period == null || period.isBlank()) {
            return YearMonth.now().toString();
        }
        return YearMonth.parse(period.trim()).toString();
    }

    private BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
