package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Payroll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    @Query("""
           SELECT p FROM Payroll p
           JOIN FETCH p.employee e
           LEFT JOIN FETCH e.department
           WHERE p.payPeriod = :period
           """)
    List<Payroll> findByPayPeriod(@Param("period") String period);

    Optional<Payroll> findByEmployee_EmployeeIdAndPayPeriod(Long employeeId, String payPeriod);

    @Query("SELECT COALESCE(SUM(p.netPay), 0) FROM Payroll p WHERE p.payPeriod = :period")
    BigDecimal sumNetPayForPeriod(@Param("period") String period);

    long countByPayPeriod(String payPeriod);

    /** Every payslip for one employee, most recent first ("My Salary"). */
    @Query("""
           SELECT p FROM Payroll p
           JOIN FETCH p.employee e
           LEFT JOIN FETCH e.department
           WHERE e.employeeId = :employeeId
           ORDER BY p.payPeriod DESC
           """)
    List<Payroll> findMine(@Param("employeeId") Long employeeId);

}
