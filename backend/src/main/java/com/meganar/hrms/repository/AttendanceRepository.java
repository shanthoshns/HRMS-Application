package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    /**
     * Number of employees with the given attendance status on the given day.
     * Counted DISTINCT on employee so a duplicated row can never inflate the card.
     */
    @Query("""
           SELECT COUNT(DISTINCT a.employee.employeeId) FROM Attendance a
           WHERE a.attendanceDate = :date
             AND a.status = :status
           """)
    long countByDateAndStatus(@Param("date") LocalDate date,
                              @Param("status") Attendance.Status status);

    /** Attendance for a set of employees across a date range — powers weekly timesheets. */
    @Query("""
           SELECT a FROM Attendance a
           JOIN FETCH a.employee
           WHERE a.employee.employeeId IN :employeeIds
             AND a.attendanceDate BETWEEN :fromDate AND :toDate
           """)
    List<Attendance> findForEmployeesBetween(@Param("employeeIds") java.util.Collection<Long> employeeIds,
                                             @Param("fromDate") LocalDate fromDate,
                                             @Param("toDate") LocalDate toDate);

    /** The single row for one employee on one day — the table has UNIQUE (employee_id, attendance_date). */
    Optional<Attendance> findByEmployee_EmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);

    /** Every row for a day, employee join-fetched, for the "Mark Today's Attendance" grid. */
    @Query("""
           SELECT a FROM Attendance a
           JOIN FETCH a.employee e
           LEFT JOIN FETCH e.department
           WHERE a.attendanceDate = :date
           """)
    List<Attendance> findAllForDate(@Param("date") LocalDate date);

    /**
     * Attendance log with optional employee / date-range / status filters, newest first.
     * Every filter is nullable so one query covers the whole log and any narrowed view.
     */
    @Query(value = """
           SELECT a FROM Attendance a
           JOIN a.employee e
           WHERE (:employeeId IS NULL OR e.employeeId = :employeeId)
             AND (CAST(:fromDate AS date) IS NULL OR a.attendanceDate >= :fromDate)
             AND (CAST(:toDate AS date) IS NULL OR a.attendanceDate <= :toDate)
             AND (:status IS NULL OR a.status = :status)
           """,
           countQuery = """
           SELECT COUNT(a) FROM Attendance a
           JOIN a.employee e
           WHERE (:employeeId IS NULL OR e.employeeId = :employeeId)
             AND (CAST(:fromDate AS date) IS NULL OR a.attendanceDate >= :fromDate)
             AND (CAST(:toDate AS date) IS NULL OR a.attendanceDate <= :toDate)
             AND (:status IS NULL OR a.status = :status)
           """)
    Page<Attendance> searchLog(@Param("employeeId") Long employeeId,
                               @Param("fromDate") LocalDate fromDate,
                               @Param("toDate") LocalDate toDate,
                               @Param("status") Attendance.Status status,
                               Pageable pageable);

    /**
     * Team-scoped log: same filters, but restricted to a set of employees. Used for the
     * Team Lead view so a lead sees only their own team's records, never the whole company.
     * The caller must pass a non-empty set; an empty team is handled before calling.
     */
    @Query(value = """
           SELECT a FROM Attendance a
           JOIN a.employee e
           WHERE e.employeeId IN :ids
             AND (:employeeId IS NULL OR e.employeeId = :employeeId)
             AND (CAST(:fromDate AS date) IS NULL OR a.attendanceDate >= :fromDate)
             AND (CAST(:toDate AS date) IS NULL OR a.attendanceDate <= :toDate)
             AND (:status IS NULL OR a.status = :status)
           """,
           countQuery = """
           SELECT COUNT(a) FROM Attendance a
           JOIN a.employee e
           WHERE e.employeeId IN :ids
             AND (:employeeId IS NULL OR e.employeeId = :employeeId)
             AND (CAST(:fromDate AS date) IS NULL OR a.attendanceDate >= :fromDate)
             AND (CAST(:toDate AS date) IS NULL OR a.attendanceDate <= :toDate)
             AND (:status IS NULL OR a.status = :status)
           """)
    Page<Attendance> searchLogForTeam(@Param("ids") java.util.Collection<Long> ids,
                                      @Param("employeeId") Long employeeId,
                                      @Param("fromDate") LocalDate fromDate,
                                      @Param("toDate") LocalDate toDate,
                                      @Param("status") Attendance.Status status,
                                      Pageable pageable);

    /** Unpaged version of the same filter, used to total up working hours for a period. */
    @Query("""
           SELECT a FROM Attendance a
           JOIN a.employee e
           WHERE (:employeeId IS NULL OR e.employeeId = :employeeId)
             AND (CAST(:fromDate AS date) IS NULL OR a.attendanceDate >= :fromDate)
             AND (CAST(:toDate AS date) IS NULL OR a.attendanceDate <= :toDate)
           ORDER BY a.attendanceDate DESC
           """)
    List<Attendance> findForSummary(@Param("employeeId") Long employeeId,
                                    @Param("fromDate") LocalDate fromDate,
                                    @Param("toDate") LocalDate toDate);

    /** Team-scoped version of findForSummary, restricted to a set of employees. */
    @Query("""
           SELECT a FROM Attendance a
           JOIN a.employee e
           WHERE e.employeeId IN :ids
             AND (:employeeId IS NULL OR e.employeeId = :employeeId)
             AND (CAST(:fromDate AS date) IS NULL OR a.attendanceDate >= :fromDate)
             AND (CAST(:toDate AS date) IS NULL OR a.attendanceDate <= :toDate)
           ORDER BY a.attendanceDate DESC
           """)
    List<Attendance> findForSummaryForTeam(@Param("ids") java.util.Collection<Long> ids,
                                           @Param("employeeId") Long employeeId,
                                           @Param("fromDate") LocalDate fromDate,
                                           @Param("toDate") LocalDate toDate);

    /**
     * PRESENT counts grouped by month, for the Reports attendance trend.
     * Returns rows of ['YYYY-MM', count]. Native because to_char is PostgreSQL's.
     */
    @Query(value = """
           SELECT to_char(attendance_date, 'YYYY-MM') AS ym, COUNT(*)
           FROM attendance
           WHERE attendance_date >= :fromDate AND status = 'PRESENT'
           GROUP BY 1
           ORDER BY 1
           """, nativeQuery = true)
    List<Object[]> countPresentByMonthSince(@Param("fromDate") LocalDate fromDate);
}
