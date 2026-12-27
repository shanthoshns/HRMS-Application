package com.meganar.hrms.controller;

import com.meganar.hrms.entity.AuditLog;
import com.meganar.hrms.repository.AuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only audit trail. Restricted to ADMIN in SecurityConfig. */
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    public ResponseEntity<List<AuditLog>> recent(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        int capped = Math.min(Math.max(size, 1), 200);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(auditLogRepository
                        .findAllByOrderByCreatedAtDescAuditIdDesc(PageRequest.of(Math.max(page, 0), capped))
                        .getContent());
    }
}
