package com.meganar.hrms.repository;

import com.meganar.hrms.entity.JobPosting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {

    /** All postings for the admin list, department eager-loaded, newest first. */
    @Query("""
           SELECT j FROM JobPosting j
           LEFT JOIN FETCH j.department
           ORDER BY j.createdAt DESC, j.jobId DESC
           """)
    List<JobPosting> findAllForAdmin();

    /** Only OPEN postings — the public Careers page (pass 2) reads through this. */
    @Query("""
           SELECT j FROM JobPosting j
           LEFT JOIN FETCH j.department
           WHERE j.status = :status
           ORDER BY j.createdAt DESC, j.jobId DESC
           """)
    List<JobPosting> findByStatus(@Param("status") JobPosting.Status status);

    long countByStatus(JobPosting.Status status);
}
