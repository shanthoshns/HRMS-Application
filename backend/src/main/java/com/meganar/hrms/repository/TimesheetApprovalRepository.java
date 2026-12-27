package com.meganar.hrms.repository;

import com.meganar.hrms.entity.TimesheetApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimesheetApprovalRepository extends JpaRepository<TimesheetApproval, Long> {

    Optional<TimesheetApproval> findByEmployee_EmployeeIdAndWeekStart(Long employeeId, LocalDate weekStart);

    List<TimesheetApproval> findByWeekStart(LocalDate weekStart);
}
