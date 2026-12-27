package com.meganar.hrms.controller;

import com.meganar.hrms.dto.JobPostingRequest;
import com.meganar.hrms.dto.JobPostingResponse;
import com.meganar.hrms.service.JobPostingService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recruitment/jobs")
public class JobPostingController {

    private final JobPostingService jobService;

    public JobPostingController(JobPostingService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public ResponseEntity<List<JobPostingResponse>> getAll() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(jobService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobPostingResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.getById(id));
    }

    @PostMapping
    public ResponseEntity<JobPostingResponse> create(@Valid @RequestBody JobPostingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<JobPostingResponse> update(@PathVariable Long id,
                                                     @Valid @RequestBody JobPostingRequest request) {
        return ResponseEntity.ok(jobService.update(id, request));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<JobPostingResponse> close(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.close(id));
    }

    @PostMapping("/{id}/reopen")
    public ResponseEntity<JobPostingResponse> reopen(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.reopen(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        jobService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
