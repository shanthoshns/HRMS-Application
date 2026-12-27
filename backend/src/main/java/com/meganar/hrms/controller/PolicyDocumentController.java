package com.meganar.hrms.controller;

import com.meganar.hrms.dto.PolicyDocumentResponse;
import com.meganar.hrms.service.PolicyDocumentService;
import com.meganar.hrms.service.PolicyDocumentService.FileHandle;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Policy documents API.
 * Upload / delete / share are restricted to ADMIN and HR in SecurityConfig; listing,
 * download and preview are available to any authenticated user (per requirement 9).
 */
@RestController
@RequestMapping("/api/policy-documents")
public class PolicyDocumentController {

    private final PolicyDocumentService documentService;

    public PolicyDocumentController(PolicyDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public ResponseEntity<List<PolicyDocumentResponse>> getAll() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(documentService.getAll());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PolicyDocumentResponse> upload(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(documentService.upload(name, description, file));
    }

    /** Download the original file as an attachment. */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        return serve(documentService.getFile(id), true);
    }

    /** Inline preview (PDFs render in the browser; other types download). */
    @GetMapping("/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable Long id) {
        return serve(documentService.getFile(id), false);
    }

    /** Generates/returns a public share token and a ready-to-copy link. */
    @PostMapping("/{id}/share")
    public ResponseEntity<Map<String, String>> share(@PathVariable Long id, HttpServletRequest request) {
        String token = documentService.share(id);
        String base = request.getScheme() + "://" + request.getServerName()
                + (request.getServerPort() == 80 || request.getServerPort() == 443
                    ? "" : ":" + request.getServerPort());
        String shareUrl = base + "/api/public/policy-documents/" + token;
        return ResponseEntity.ok(Map.of("shareToken", token, "shareUrl", shareUrl));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Serves a resolved file inline or as an attachment. */
    static ResponseEntity<Resource> serve(FileHandle handle, boolean asAttachment) {
        Resource resource = new PathResource(handle.path());
        String disposition = (asAttachment ? "attachment" : "inline")
                + "; filename=\"" + safeName(handle.originalName()) + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .contentType(mediaTypeFor(handle.fileType()))
                .body(resource);
    }

    static MediaType mediaTypeFor(String fileType) {
        if (fileType == null) return MediaType.APPLICATION_OCTET_STREAM;
        return switch (fileType.toLowerCase()) {
            case "pdf" -> MediaType.APPLICATION_PDF;
            case "doc" -> MediaType.parseMediaType("application/msword");
            case "docx" -> MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }

    static String safeName(String name) {
        return name == null ? "document" : name.replaceAll("[\\r\\n\"]", "_");
    }
}
