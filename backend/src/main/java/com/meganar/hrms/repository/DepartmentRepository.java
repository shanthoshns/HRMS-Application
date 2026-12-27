package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByNameIgnoreCase(String name);

    /**
     * departments.head_employee_id references employees(employee_id) with no ON DELETE rule,
     * so deleting an employee who heads a department would otherwise fail on a FK violation.
     * Called before the delete to release the reference.
     */
    @Modifying
    @Query("UPDATE Department d SET d.headEmployeeId = NULL WHERE d.headEmployeeId = :employeeId")
    int clearHeadEmployee(@Param("employeeId") Long employeeId);

    /**
     * Releases job postings that point at this department before it's deleted.
     * job_postings.department_id references departments with no ON DELETE rule, so a
     * posting would otherwise block the delete on a foreign-key violation. Native because
     * job_postings has no JPA entity yet (the Recruitment module isn't built).
     */
    @Modifying
    @Query(value = "UPDATE job_postings SET department_id = NULL WHERE department_id = :departmentId",
           nativeQuery = true)
    int detachJobPostings(@Param("departmentId") Long departmentId);
}
