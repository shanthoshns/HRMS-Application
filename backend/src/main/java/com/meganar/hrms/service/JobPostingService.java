package com.meganar.hrms.service;

import com.meganar.hrms.dto.JobPostingRequest;
import com.meganar.hrms.dto.JobPostingResponse;
import com.meganar.hrms.entity.Department;
import com.meganar.hrms.entity.JobPosting;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.ApplicantRepository;
import com.meganar.hrms.repository.DepartmentRepository;
import com.meganar.hrms.repository.InterviewRepository;
import com.meganar.hrms.repository.JobPostingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class JobPostingService {

    private final JobPostingRepository jobRepository;
    private final DepartmentRepository departmentRepository;
    private final ApplicantRepository applicantRepository;
    private final InterviewRepository interviewRepository;
    private final NotificationService notificationService;

    public JobPostingService(JobPostingRepository jobRepository,
                             DepartmentRepository departmentRepository,
                             ApplicantRepository applicantRepository,
                             InterviewRepository interviewRepository,
                             NotificationService notificationService) {
        this.jobRepository = jobRepository;
        this.departmentRepository = departmentRepository;
        this.applicantRepository = applicantRepository;
        this.interviewRepository = interviewRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<JobPostingResponse> getAll() {
        return jobRepository.findAllForAdmin().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public JobPostingResponse getById(Long id) {
        return toResponse(findJobOrThrow(id));
    }

    @Transactional
    public JobPostingResponse create(JobPostingRequest request) {
        JobPosting job = new JobPosting();
        applyRequest(job, request);
        job.setStatus(JobPosting.Status.OPEN);
        JobPosting saved = jobRepository.save(job);
        notificationService.createSystem("Job Posted", "New job posting: " + saved.getTitle());
        return toResponse(saved);
    }

    @Transactional
    public JobPostingResponse update(Long id, JobPostingRequest request) {
        JobPosting job = findJobOrThrow(id);
        applyRequest(job, request);
        return toResponse(jobRepository.save(job));
    }

    /** Close a posting. Existing applicants stay linked; it just leaves the careers page. */
    @Transactional
    public JobPostingResponse close(Long id) {
        JobPosting job = findJobOrThrow(id);
        if (job.getStatus() == JobPosting.Status.CLOSED) {
            throw new InvalidOperationException("This job is already closed");
        }
        job.setStatus(JobPosting.Status.CLOSED);
        JobPosting saved = jobRepository.save(job);
        notificationService.createSystem("Job Closed", "Job posting closed: " + saved.getTitle());
        return toResponse(saved);
    }

    @Transactional
    public JobPostingResponse reopen(Long id) {
        JobPosting job = findJobOrThrow(id);
        if (job.getStatus() == JobPosting.Status.OPEN) {
            throw new InvalidOperationException("This job is already open");
        }
        job.setStatus(JobPosting.Status.OPEN);
        JobPosting saved = jobRepository.save(job);
        notificationService.createSystem("Job Reopened", "Job posting reopened: " + saved.getTitle());
        return toResponse(saved);
    }

    /**
     * Delete a posting. applicants.job_id is ON DELETE CASCADE, and interviews cascade
     * from applicants, so the database removes the whole tree for us.
     */
    @Transactional
    public void delete(Long id) {
        JobPosting job = findJobOrThrow(id);
        jobRepository.delete(job);
    }

    // ------------------------------------------------------------- internals

    private JobPosting findJobOrThrow(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job posting not found with id: " + id));
    }

    private void applyRequest(JobPosting job, JobPostingRequest request) {
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        job.setTitle(request.getTitle().trim());
        job.setDepartment(department);
        job.setJobType(request.getJobType().trim());
        job.setDescription(request.getDescription());
        job.setRequirements(request.getRequirements());
        job.setLocation(request.getLocation());
        job.setSalaryMin(request.getSalaryMin());
        job.setSalaryMax(request.getSalaryMax());

        if (request.getSalaryMin() != null && request.getSalaryMax() != null
                && request.getSalaryMin().compareTo(request.getSalaryMax()) > 0) {
            throw new InvalidOperationException("Minimum salary cannot exceed maximum salary");
        }
    }

    private JobPostingResponse toResponse(JobPosting job) {
        JobPostingResponse dto = new JobPostingResponse();
        dto.setJobId(job.getJobId());
        dto.setTitle(job.getTitle());
        dto.setDepartmentId(job.getDepartment() != null ? job.getDepartment().getDepartmentId() : null);
        dto.setDepartmentName(job.getDepartment() != null ? job.getDepartment().getName() : null);
        dto.setJobType(job.getJobType());
        dto.setDescription(job.getDescription());
        dto.setRequirements(job.getRequirements());
        dto.setLocation(job.getLocation());
        dto.setSalaryMin(job.getSalaryMin());
        dto.setSalaryMax(job.getSalaryMax());
        dto.setStatus(job.getStatus().name());
        dto.setApplicantCount(applicantRepository.countByJob_JobId(job.getJobId()));
        dto.setInterviewCount(interviewRepository.countByApplicant_Job_JobId(job.getJobId()));
        dto.setCreatedAt(job.getCreatedAt());
        return dto;
    }
}
