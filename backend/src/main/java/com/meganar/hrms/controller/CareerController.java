package com.meganar.hrms.controller;

import com.meganar.hrms.dto.PublicJobResponse;
import com.meganar.hrms.service.CareerService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Public, unauthenticated careers API. Whitelisted in SecurityConfig under /api/careers/**.
 * Candidates are not logged in, so nothing here requires a token.
 */
@RestController
@RequestMapping("/api/careers")
public class CareerController {

    private final CareerService careerService;

    public CareerController(CareerService careerService) {
        this.careerService = careerService;
    }

    @GetMapping("/jobs")
    public ResponseEntity<List<PublicJobResponse>> listJobs() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(careerService.listOpenJobs());
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<PublicJobResponse> getJob(@PathVariable Long id) {
        return ResponseEntity.ok(careerService.getOpenJob(id));
    }

    /** Multipart application: form fields + résumé file. */
    @PostMapping(value = "/jobs/{id}/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> apply(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String coverLetter,
            @RequestPart("resume") MultipartFile resume) {
        careerService.apply(id, name, email, phone, coverLetter, resume);
        return ResponseEntity.ok(Map.of("message", "Application submitted successfully"));
    }
}
