package com.meganar.hrms.controller;

import com.meganar.hrms.dto.EmployeeRequestCreateRequest;
import com.meganar.hrms.dto.EmployeeRequestResponse;
import com.meganar.hrms.dto.RequestReviewRequest;
import com.meganar.hrms.dto.RequestStatsResponse;
import com.meganar.hrms.service.EmployeeRequestService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employee-requests")
public class EmployeeRequestController {

    private final EmployeeRequestService requestService;

    public EmployeeRequestController(EmployeeRequestService requestService) {
        this.requestService = requestService;
    }

    /** List, optionally filtered: /api/employee-requests?status=IN_REVIEW */
    @GetMapping
    public ResponseEntity<List<EmployeeRequestResponse>> list(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(requestService.list(status));
    }

    @GetMapping("/stats")
    public ResponseEntity<RequestStatsResponse> stats() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(requestService.getStats());
    }

    /** Full details for the Details / View dialog — always available, any status. */
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeRequestResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.getById(id));
    }

    /** Used by the future Employee / Team Lead modules to raise a request. */
    @PostMapping
    public ResponseEntity<EmployeeRequestResponse> create(
            @Valid @RequestBody EmployeeRequestCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.create(request));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<EmployeeRequestResponse> approve(
            @PathVariable Long id,
            @RequestBody(required = false) RequestReviewRequest body) {
        return ResponseEntity.ok(requestService.approve(id, body != null ? body.getRemarks() : null));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<EmployeeRequestResponse> reject(
            @PathVariable Long id,
            @RequestBody(required = false) RequestReviewRequest body) {
        return ResponseEntity.ok(requestService.reject(id, body != null ? body.getRemarks() : null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requestService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
