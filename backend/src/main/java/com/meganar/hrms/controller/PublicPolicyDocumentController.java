package com.meganar.hrms.controller;

import com.meganar.hrms.service.PolicyDocumentService;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public, unauthenticated access to shared policy documents (whitelisted under
 * /api/public/** in SecurityConfig). Only documents an admin explicitly shared have a
 * token, and the token is a random UUID, so nothing is exposed unless it was shared.
 */
@RestController
@RequestMapping("/api/public/policy-documents")
public class PublicPolicyDocumentController {

    private final PolicyDocumentService documentService;

    public PublicPolicyDocumentController(PolicyDocumentService documentService) {
        this.documentService = documentService;
    }

    /** Opens a shared document inline (PDF previews in-browser). */
    @GetMapping("/{token}")
    public ResponseEntity<Resource> getShared(@PathVariable String token) {
        return PolicyDocumentController.serve(documentService.getFileByShareToken(token), false);
    }
}
