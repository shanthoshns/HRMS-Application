package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByEmail(String email);

    Optional<Employee> findByEmailIgnoreCase(String email);

    /** Resolves the employee profile behind a logged-in user account. */
    Optional<Employee> findByUser_EmailIgnoreCase(String email);

    /**
     * Search + filter + paginate, all done in PostgreSQL.
     *
     * Every filter is optional: a null parameter disables that clause, so one query
     * serves "everything", "IT department only", "search for riy", and any combination.
     * Sorting comes from the Pageable so the caller controls it.
     */
    @Query(value = """
           SELECT e FROM Employee e
           LEFT JOIN e.department d
           WHERE (:search IS NULL OR :search = ''
                  OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(e.roleTitle) LIKE LOWER(CONCAT('%', :search, '%')))
             AND (:departmentId IS NULL OR d.departmentId = :departmentId)
             AND (:status IS NULL OR e.status = :status)
           """,
           countQuery = """
           SELECT COUNT(e) FROM Employee e
           LEFT JOIN e.department d
           WHERE (:search IS NULL OR :search = ''
                  OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(e.roleTitle) LIKE LOWER(CONCAT('%', :search, '%')))
             AND (:departmentId IS NULL OR d.departmentId = :departmentId)
             AND (:status IS NULL OR e.status = :status)
           """)
    Page<Employee> searchPaged(@Param("search") String search,
                               @Param("departmentId") Long departmentId,
                               @Param("status") Employee.Status status,
                               Pageable pageable);

    /** Full roster, alphabetical — used by Attendance, Payroll and Reports. */
    @Query("""
           SELECT e FROM Employee e
           LEFT JOIN FETCH e.department
           ORDER BY e.fullName ASC
           """)
    List<Employee> findAllForLookup();

    /** Direct reports of a team lead, department eager-loaded for the team screens. */
    @Query("""
           SELECT e FROM Employee e
           LEFT JOIN FETCH e.department
           WHERE e.manager.employeeId = :managerId
           ORDER BY e.fullName ASC
           """)
    List<Employee> findTeamOf(@Param("managerId") Long managerId);

    long countByManager_EmployeeId(Long managerId);

    /** Employees explicitly marked as team leads. */
    @Query("""
           SELECT e FROM Employee e
           LEFT JOIN FETCH e.department
           WHERE e.teamLead = true
           ORDER BY e.fullName ASC
           """)
    List<Employee> findLeads();

    long countByStatus(Employee.Status status);

    long countByDepartment_DepartmentId(Long departmentId);

    long countByStatusNot(Employee.Status status);

    /**
     * Most recently added employees, newest first. The department is join-fetched so the
     * dashboard list can show "Department · Role" without an extra query per row.
     */
    @Query("""
           SELECT e FROM Employee e
           LEFT JOIN FETCH e.department
           ORDER BY e.createdAt DESC, e.employeeId DESC
           """)
    List<Employee> findRecent(Pageable pageable);

    /**
     * Cheap change-fingerprint across every table the dashboard reads from.
     * The frontend polls this instead of the full summary payload: the summary is only
     * refetched when this string actually changes, so an idle dashboard costs one tiny
     * query per poll rather than a full aggregate rebuild.
     *
     * PostgreSQL-specific (FILTER clause, ::text casts) — this project targets Postgres only.
     */
    @Query(value = """
           SELECT concat_ws('|',
             (SELECT concat(COUNT(*), '~', COALESCE(MAX(updated_at)::text, '0')) FROM employees),
             (SELECT concat(COUNT(*), '~', COALESCE(MAX(created_at)::text, '0'), '~',
                            COALESCE(MAX(check_out)::text, '0'), '~',
                            COUNT(*) FILTER (WHERE status = 'PRESENT')) FROM attendance),
             (SELECT concat(COUNT(*), '~', COALESCE(MAX(updated_at)::text, '0'), '~',
                            COUNT(*) FILTER (WHERE status = 'PENDING')) FROM leave_requests),
             (SELECT concat(COUNT(*), '~', COALESCE(MAX(generated_at)::text, '0')) FROM payroll),
             (SELECT concat(COUNT(*), '~', COALESCE(MAX(updated_at)::text, '0'), '~',
                            COUNT(*) FILTER (WHERE status = 'OPEN')) FROM job_postings),
             (SELECT concat(COUNT(*), '~', COALESCE(MAX(updated_at)::text, '0'), '~',
                            COUNT(*) FILTER (WHERE stage = 'OFFER'), '~',
                            COUNT(*) FILTER (WHERE stage = 'HIRED')) FROM applicants),
             (SELECT concat(COUNT(*), '~', COALESCE(MAX(created_at)::text, '0')) FROM interviews)
           )
           """, nativeQuery = true)
    String findDashboardFingerprint();

    /**
     * Headcount per department (departments with nobody in them still appear, at zero).
     * Returns rows of [departmentName, count] — powers the Reports bar chart.
     */
    @Query("""
           SELECT d.name, COUNT(e)
           FROM Department d
           LEFT JOIN Employee e ON e.department = d AND e.status <> :excludedStatus
           GROUP BY d.departmentId, d.name
           ORDER BY d.name ASC
           """)
    List<Object[]> countHeadcountByDepartment(@Param("excludedStatus") Employee.Status excludedStatus);

    /** Employee ids of everyone whose login role is HR or ADMIN — the HR desk recipients. */
    @Query("""
           SELECT e.employeeId FROM Employee e
           WHERE e.user IS NOT NULL AND e.user.role.name IN ('HR', 'ADMIN')
           """)
    java.util.List<Long> findHrEmployeeIds();

}
