package com.meganar.hrms.repository;

import com.meganar.hrms.entity.EmployeeRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRequestRepository extends JpaRepository<EmployeeRequest, Long> {

    /** All requests, newest first, with employee + department eager-loaded for the list. */
    @Query("""
           SELECT r FROM EmployeeRequest r
           JOIN FETCH r.employee e
           LEFT JOIN FETCH e.department
           ORDER BY r.createdAt DESC, r.requestId DESC
           """)
    List<EmployeeRequest> findAllForBoard();

    /** Same filtered by status (null returns everything — see service). */
    @Query("""
           SELECT r FROM EmployeeRequest r
           JOIN FETCH r.employee e
           LEFT JOIN FETCH e.department
           WHERE r.status = :status
           ORDER BY r.createdAt DESC, r.requestId DESC
           """)
    List<EmployeeRequest> findByStatusForBoard(@Param("status") EmployeeRequest.Status status);

    /** Single request with employee + department for the Details / View dialog. */
    @Query("""
           SELECT r FROM EmployeeRequest r
           JOIN FETCH r.employee e
           LEFT JOIN FETCH e.department
           WHERE r.requestId = :id
           """)
    Optional<EmployeeRequest> findByIdForBoard(@Param("id") Long id);

    long countByStatus(EmployeeRequest.Status status);

    /** Requests raised by one employee, newest first (Employee self-service). */
    @Query("""
           SELECT r FROM EmployeeRequest r
           JOIN FETCH r.employee e
           LEFT JOIN FETCH e.department
           WHERE e.employeeId = :employeeId
           ORDER BY r.createdAt DESC, r.requestId DESC
           """)
    List<EmployeeRequest> findMine(@Param("employeeId") Long employeeId);

}
