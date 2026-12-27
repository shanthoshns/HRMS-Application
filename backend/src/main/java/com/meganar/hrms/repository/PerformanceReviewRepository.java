package com.meganar.hrms.repository;

import com.meganar.hrms.entity.PerformanceReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PerformanceReviewRepository extends JpaRepository<PerformanceReview, Long> {

    /** Reviews written for the members of a given team lead's team. */
    @Query("""
           SELECT r FROM PerformanceReview r
           JOIN FETCH r.employee e
           LEFT JOIN FETCH r.reviewer
           WHERE e.manager.employeeId = :managerId
           ORDER BY r.createdAt DESC, r.reviewId DESC
           """)
    List<PerformanceReview> findForTeam(@Param("managerId") Long managerId);

    /** Reviews written about one employee, newest first ("My Reviews"). */
    @Query("""
           SELECT r FROM PerformanceReview r
           LEFT JOIN FETCH r.reviewer
           WHERE r.employee.employeeId = :employeeId
           ORDER BY r.createdAt DESC, r.reviewId DESC
           """)
    List<PerformanceReview> findByEmployee(@Param("employeeId") Long employeeId);

}
