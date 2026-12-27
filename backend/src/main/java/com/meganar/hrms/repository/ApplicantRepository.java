package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Applicant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApplicantRepository extends JpaRepository<Applicant, Long> {

    /** All applicants with their job eager-loaded, newest application first. */
    @Query("""
           SELECT a FROM Applicant a
           JOIN FETCH a.job j
           LEFT JOIN FETCH j.department
           ORDER BY a.appliedDate DESC, a.applicantId DESC
           """)
    List<Applicant> findAllForBoard();

    long countByJob_JobId(Long jobId);

    long countByStage(Applicant.Stage stage);
}
