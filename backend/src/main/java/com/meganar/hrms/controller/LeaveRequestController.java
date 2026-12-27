package com.meganar.hrms.controller;

import com.meganar.hrms.dto.LeaveCreateRequest;
import com.meganar.hrms.dto.LeaveRequestResponse;
import com.meganar.hrms.dto.RequestStatsResponse;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.service.FileStorageService;
import com.meganar.hrms.service.LeaveRequestService;
import jakarta.validation.Valid;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/leave-requests")
public class LeaveRequestController {

    private final LeaveRequestService leaveService;
    private final FileStorageService fileStorageService;

    public LeaveRequestController(LeaveRequestService leaveService,
                                  FileStorageService fileStorageService) {
        this.leaveService = leaveService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public ResponseEntity<List<LeaveRequestResponse>> list(@RequestParam(required = false) String status) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(leaveService.list(status));
    }

    @GetMapping("/stats")
    public ResponseEntity<RequestStatsResponse> stats() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(leaveService.getStats());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeaveRequestResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(leaveService.getById(id));
    }

    /**
     * JSON create (no attachment). Works for short leaves (<= 3 days). A long leave sent
     * here without a certificate is rejected by the service — use the multipart endpoint.
     */
    @PostMapping
    public ResponseEntity<LeaveRequestResponse> create(@Valid @RequestBody LeaveCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveService.create(request));
    }

    /**
     * Multipart create with an optional certificate file. Required for leaves longer than
     * 3 days; optional otherwise. The employee module posts here as multipart/form-data
     * with the leave fields plus a 'certificate' file part.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LeaveRequestResponse> createWithCertificate(
            @RequestParam Long employeeId,
            @RequestParam String leaveType,
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) String reason,
            @RequestParam(required = false) MultipartFile certificate) {
        LeaveCreateRequest req = new LeaveCreateRequest();
        req.setEmployeeId(employeeId);
        req.setLeaveType(leaveType);
        req.setFromDate(fromDate);
        req.setToDate(toDate);
        req.setReason(reason);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveService.create(req, certificate));
    }

    /** Downloads the certificate attached to a leave request, if any. */
    @GetMapping("/{id}/certificate")
    public ResponseEntity<Resource> downloadCertificate(@PathVariable Long id) {
        LeaveRequestResponse lr = leaveService.getById(id);
        if (lr.getCertificatePath() == null || lr.getCertificatePath().isBlank()) {
            throw new ResourceNotFoundException("No certificate attached to this leave request");
        }
        Path file = fileStorageService.resolveStored(lr.getCertificatePath());
        if (!Files.exists(file)) {
            throw new ResourceNotFoundException("Certificate file is missing on the server");
        }
        Resource resource = new PathResource(file);
        String name = lr.getCertificatePath().toLowerCase();
        MediaType type = name.endsWith(".pdf") ? MediaType.APPLICATION_PDF
                : name.endsWith(".png") ? MediaType.IMAGE_PNG
                : (name.endsWith(".jpg") || name.endsWith(".jpeg")) ? MediaType.IMAGE_JPEG
                : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok()
                .contentType(type)
                // "inline" so the browser renders it in a tab rather than force-downloading.
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + lr.getCertificatePath() + "\"")
                .body(resource);
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<LeaveRequestResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(leaveService.approve(id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<LeaveRequestResponse> reject(@PathVariable Long id) {
        return ResponseEntity.ok(leaveService.reject(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        leaveService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
