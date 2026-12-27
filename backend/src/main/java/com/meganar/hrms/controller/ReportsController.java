package com.meganar.hrms.controller;

import com.meganar.hrms.dto.ReportsResponse;
import com.meganar.hrms.service.ReportsService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @GetMapping("/summary")
    public ResponseEntity<ReportsResponse> getSummary() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(reportsService.getSummary());
    }
}
