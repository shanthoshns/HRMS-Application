package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    long countByApplicant_Job_JobId(Long jobId);

    List<Interview> findByApplicant_ApplicantIdOrderByInterviewDateDescInterviewTimeDesc(Long applicantId);

    long count();
}
