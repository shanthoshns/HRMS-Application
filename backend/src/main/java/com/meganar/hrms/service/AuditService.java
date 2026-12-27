package com.meganar.hrms.service;

import com.meganar.hrms.entity.AuditLog;
import com.meganar.hrms.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Writes an audit row in its own transaction so that a rolled-back business
     * operation still leaves evidence that the attempt happened.
     * Never throws — auditing must not break the request it is recording.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String actorEmail, String action, String resource,
                       int statusCode, String clientIp, String detail) {
        try {
            AuditLog log = new AuditLog();
            log.setActorEmail(actorEmail);
            log.setAction(action);
            log.setResource(truncate(resource, 300));
            log.setStatusCode(statusCode);
            log.setSuccess(statusCode >= 200 && statusCode < 400);
            log.setClientIp(truncate(clientIp, 60));
            log.setDetail(truncate(detail, 500));
            auditLogRepository.save(log);
        } catch (Exception ignored) {
            // Auditing is best-effort; failing here must not fail the user's request.
        }
    }

    private String truncate(String v, int max) {
        if (v == null) return null;
        return v.length() <= max ? v : v.substring(0, max);
    }
}
