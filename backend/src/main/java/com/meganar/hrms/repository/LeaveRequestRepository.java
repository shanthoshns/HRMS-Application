package com.meganar.hrms.repository;

import com.meganar.hrms.entity.LeaveRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    /** Leave requests raised by the direct reports of a given team lead. */
    @Query("""
           SELECT lr FROM LeaveRequest lr
           JOIN FETCH lr.employee e
           LEFT JOIN FETCH e.department
           WHERE e.manager.employeeId = :managerId
           ORDER BY lr.createdAt DESC, lr.leaveId DESC
           """)
    List<LeaveRequest> findTeamLeaves(@Param("managerId") Long managerId);

    @Query("""
           SELECT COUNT(lr) FROM LeaveRequest lr
           WHERE lr.employee.manager.employeeId = :managerId AND lr.status = :status
           """)
    long countTeamLeavesByStatus(@Param("managerId") Long managerId,
                                 @Param("status") LeaveRequest.Status status);

    long countByStatus(LeaveRequest.Status status);

    /** All leave requests, newest first, employee + department eager-loaded for the list. */
    @Query("""
           SELECT lr FROM LeaveRequest lr
           JOIN FETCH lr.employee e
           LEFT JOIN FETCH e.department
           ORDER BY lr.createdAt DESC, lr.leaveId DESC
           """)
    List<LeaveRequest> findAllForBoard();

    /** Same, filtered by a single status. */
    @Query("""
           SELECT lr FROM LeaveRequest lr
           JOIN FETCH lr.employee e
           LEFT JOIN FETCH e.department
           WHERE lr.status = :status
           ORDER BY lr.createdAt DESC, lr.leaveId DESC
           """)
    List<LeaveRequest> findByStatusForBoard(@Param("status") LeaveRequest.Status status);

    /** Single request with employee + department for the Detail / View dialog. */
    @Query("""
           SELECT lr FROM LeaveRequest lr
           JOIN FETCH lr.employee e
           LEFT JOIN FETCH e.department
           LEFT JOIN FETCH lr.approvedBy
           WHERE lr.leaveId = :id
           """)
    Optional<LeaveRequest> findByIdForBoard(@Param("id") Long id);

    /**
     * Leave requests in the given status, newest first, with the employee eagerly joined
     * so the dashboard can render employee details without an N+1 lazy load per row.
     */
    @Query("""
           SELECT lr FROM LeaveRequest lr
           JOIN FETCH lr.employee e
           LEFT JOIN FETCH e.department
           WHERE lr.status = :status
           ORDER BY lr.createdAt DESC, lr.leaveId DESC
           """)
    List<LeaveRequest> findByStatusOrderByNewest(@Param("status") LeaveRequest.Status status,
                                                 Pageable pageable);

    /**
     * Distinct employees whose approved leave covers the given date.
     */
    @Query("""
           SELECT COUNT(DISTINCT lr.employee.employeeId) FROM LeaveRequest lr
           WHERE lr.status IN :statuses
             AND lr.fromDate <= :date
             AND lr.toDate >= :date
           """)
    long countOnLeaveOn(@Param("date") LocalDate date,
                        @Param("statuses") Collection<LeaveRequest.Status> statuses);

    /** Leave requests raised by one employee, newest first (Employee self-service). */
    @Query("""
           SELECT lr FROM LeaveRequest lr
           JOIN FETCH lr.employee e
           LEFT JOIN FETCH e.department
           LEFT JOIN FETCH lr.approvedBy
           WHERE e.employeeId = :employeeId
           ORDER BY lr.createdAt DESC, lr.leaveId DESC
           """)
    List<LeaveRequest> findMine(@Param("employeeId") Long employeeId);

}
