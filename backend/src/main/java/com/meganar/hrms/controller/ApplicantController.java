package com.meganar.hrms.controller;

import com.meganar.hrms.dto.ApplicantResponse;
import com.meganar.hrms.dto.InterviewRequest;
import com.meganar.hrms.dto.InterviewResponse;
import com.meganar.hrms.dto.StageUpdateRequest;
import com.meganar.hrms.entity.Applicant;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.ApplicantRepository;
import com.meganar.hrms.service.ApplicantService;
import com.meganar.hrms.service.FileStorageService;
import jakarta.validation.Valid;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recruitment/applicants")
public class ApplicantController {

    private final ApplicantService applicantService;
    private final ApplicantRepository applicantRepository;
    private final FileStorageService fileStorageService;

    public ApplicantController(ApplicantService applicantService,
                               ApplicantRepository applicantRepository,
                               FileStorageService fileStorageService) {
        this.applicantService = applicantService;
        this.applicantRepository = applicantRepository;
        this.fileStorageService = fileStorageService;
    }

    /** Flat list for the Applicants tab. */
    @GetMapping
    public ResponseEntity<List<ApplicantResponse>> getAll() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(applicantService.getAll());
    }

    /** Applicants grouped by stage for the Pipeline board. */
    @GetMapping("/pipeline")
    public ResponseEntity<Map<String, List<ApplicantResponse>>> getPipeline() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(applicantService.getPipeline());
    }

    /** Move an applicant to a different pipeline stage. */
    @PatchMapping("/{id}/stage")
    public ResponseEntity<ApplicantResponse> changeStage(@PathVariable Long id,
                                                         @Valid @RequestBody StageUpdateRequest request) {
        return ResponseEntity.ok(applicantService.changeStage(id, request.getStage()));
    }

    /** Schedule an interview; advances the applicant to INTERVIEW automatically. */
    @PostMapping("/{id}/interviews")
    public ResponseEntity<InterviewResponse> scheduleInterview(@PathVariable Long id,
                                                               @Valid @RequestBody InterviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicantService.scheduleInterview(id, request));
    }

    @GetMapping("/{id}/interviews")
    public ResponseEntity<List<InterviewResponse>> getInterviews(@PathVariable Long id) {
        return ResponseEntity.ok(applicantService.getInterviews(id));
    }

    /**
     * Streams an applicant's résumé. Authenticated (admin API) on purpose — résumés are
     * private, so this is not served from the public /uploads path.
     */
    @GetMapping("/{id}/resume")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long id) {
        Applicant applicant = applicantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Applicant not found"));
        if (applicant.getResumePath() == null || applicant.getResumePath().isBlank()) {
            throw new InvalidOperationException("This applicant has no résumé on file");
        }

        Path file = fileStorageService.resolveStored(applicant.getResumePath());
        Resource resource = new PathResource(file);
        String downloadName = applicant.getName().replaceAll("\\s+", "_") + "_" + applicant.getResumePath();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + downloadName + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }
}
