package com.meganar.hrms.service;

import com.meganar.hrms.dto.PublicJobResponse;
import com.meganar.hrms.entity.Applicant;
import com.meganar.hrms.entity.JobPosting;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.ApplicantRepository;
import com.meganar.hrms.repository.JobPostingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Service
public class CareerService {

    private final JobPostingRepository jobRepository;
    private final ApplicantRepository applicantRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    public CareerService(JobPostingRepository jobRepository,
                         ApplicantRepository applicantRepository,
                         FileStorageService fileStorageService,
                         NotificationService notificationService) {
        this.jobRepository = jobRepository;
        this.applicantRepository = applicantRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    /** Only OPEN jobs are visible on the public careers page. */
    @Transactional(readOnly = true)
    public List<PublicJobResponse> listOpenJobs() {
        return jobRepository.findByStatus(JobPosting.Status.OPEN).stream()
                .map(this::toPublic)
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicJobResponse getOpenJob(Long jobId) {
        JobPosting job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (job.getStatus() != JobPosting.Status.OPEN) {
            throw new InvalidOperationException("This job is no longer accepting applications");
        }
        return toPublic(job);
    }

    /**
     * Public application submission. Stores the applicant plus their résumé file and raises
     * a "new application" notification for HR. Rejects applications to closed jobs so a stale
     * careers tab can't slip one through.
     */
    @Transactional
    public void apply(Long jobId, String name, String email, String phone,
                      String coverLetter, MultipartFile resume) {
        JobPosting job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (job.getStatus() != JobPosting.Status.OPEN) {
            throw new InvalidOperationException("This job is no longer accepting applications");
        }
        if (name == null || name.isBlank()) throw new InvalidOperationException("Full name is required");
        if (email == null || email.isBlank()) throw new InvalidOperationException("Email is required");

        String storedResume = fileStorageService.storeResume(resume);

        Applicant applicant = new Applicant();
        applicant.setJob(job);
        applicant.setName(name.trim());
        applicant.setEmail(email.trim());
        applicant.setPhone(phone != null ? phone.trim() : null);
        applicant.setCoverLetter(coverLetter);
        applicant.setResumePath(storedResume);
        applicant.setStage(Applicant.Stage.APPLIED);
        applicant.setAppliedDate(LocalDate.now());
        applicantRepository.save(applicant);

        notificationService.createSystem(
                "New Application Received",
                name.trim() + " applied for " + job.getTitle());
    }

    private PublicJobResponse toPublic(JobPosting job) {
        PublicJobResponse dto = new PublicJobResponse();
        dto.setJobId(job.getJobId());
        dto.setTitle(job.getTitle());
        dto.setDepartmentName(job.getDepartment() != null ? job.getDepartment().getName() : null);
        dto.setJobType(job.getJobType());
        dto.setDescription(job.getDescription());
        dto.setRequirements(job.getRequirements());
        dto.setLocation(job.getLocation());
        dto.setSalaryMin(job.getSalaryMin());
        dto.setSalaryMax(job.getSalaryMax());
        return dto;
    }
}
