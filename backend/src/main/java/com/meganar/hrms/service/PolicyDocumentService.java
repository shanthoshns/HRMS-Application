package com.meganar.hrms.service;

import com.meganar.hrms.dto.PolicyDocumentResponse;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.PolicyDocument;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.PolicyDocumentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PolicyDocumentService {

    /** Hard cap enforced in-app as well as by spring.servlet.multipart.max-file-size. */
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private final PolicyDocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final FileStorageService fileStorageService;

    public PolicyDocumentService(PolicyDocumentRepository documentRepository,
                                 EmployeeRepository employeeRepository,
                                 FileStorageService fileStorageService) {
        this.documentRepository = documentRepository;
        this.employeeRepository = employeeRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public List<PolicyDocumentResponse> getAll() {
        return documentRepository.findAllByOrderByCreatedAtDescDocumentIdDesc()
                .stream().map(this::toResponse).toList();
    }

    /**
     * Stores the uploaded file on disk and its metadata in PostgreSQL.
     * Rejects unsupported types (checked again in storage), oversized files, and
     * duplicate document names.
     */
    @Transactional
    public PolicyDocumentResponse upload(String name, String description, MultipartFile file) {
        if (name == null || name.isBlank()) {
            throw new InvalidOperationException("Document name is required");
        }
        if (file == null || file.isEmpty()) {
            throw new InvalidOperationException("Please choose a file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new InvalidOperationException("File too large. Maximum allowed size is 10MB");
        }
        if (documentRepository.existsByNameIgnoreCase(name.trim())) {
            throw new InvalidOperationException("A document named \"" + name.trim() + "\" already exists");
        }

        String storedName = fileStorageService.storePolicyDocument(file);

        PolicyDocument doc = new PolicyDocument();
        doc.setName(name.trim());
        doc.setDescription(description);
        doc.setFileName(file.getOriginalFilename());
        doc.setFilePath(storedName);
        doc.setFileType(fileStorageService.extensionOf(file.getOriginalFilename()).toUpperCase());
        doc.setFileSizeKb(BigDecimal.valueOf(file.getSize())
                .divide(BigDecimal.valueOf(1024), 2, RoundingMode.HALF_UP));

        Employee uploader = currentEmployee();
        if (uploader != null) {
            doc.setUploadedBy(uploader.getEmployeeId());
            doc.setUploadedByName(uploader.getFullName());
        } else {
            doc.setUploadedByName(currentEmail());
        }

        return toResponse(documentRepository.save(doc));
    }

    /** Resolves the physical file for download/preview. */
    @Transactional(readOnly = true)
    public FileHandle getFile(Long id) {
        PolicyDocument doc = findOrThrow(id);
        Path path = fileStorageService.resolveStored(doc.getFilePath());
        return new FileHandle(path, doc.getFileName(), doc.getFileType());
    }

    /** Public share access by token. */
    @Transactional(readOnly = true)
    public FileHandle getFileByShareToken(String token) {
        PolicyDocument doc = documentRepository.findByShareToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Shared document not found"));
        Path path = fileStorageService.resolveStored(doc.getFilePath());
        return new FileHandle(path, doc.getFileName(), doc.getFileType());
    }

    /**
     * Generates (once) and returns a public share token for a document. Re-sharing
     * returns the existing token so a previously shared link stays valid.
     */
    @Transactional
    public String share(Long id) {
        PolicyDocument doc = findOrThrow(id);
        if (doc.getShareToken() == null || doc.getShareToken().isBlank()) {
            doc.setShareToken(UUID.randomUUID().toString().replace("-", ""));
            documentRepository.save(doc);
        }
        return doc.getShareToken();
    }

    /** Deletes both the metadata row and the physical file. */
    @Transactional
    public void delete(Long id) {
        PolicyDocument doc = findOrThrow(id);
        fileStorageService.deleteStored(doc.getFilePath());
        documentRepository.delete(doc);
    }

    // ------------------------------------------------------------- internals

    private PolicyDocument findOrThrow(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null) ? auth.getName() : null;
    }

    private Employee currentEmployee() {
        String email = currentEmail();
        if (email == null) return null;
        Optional<Employee> byUser = employeeRepository.findByUser_EmailIgnoreCase(email);
        if (byUser.isPresent()) return byUser.get();
        return employeeRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    private PolicyDocumentResponse toResponse(PolicyDocument d) {
        PolicyDocumentResponse dto = new PolicyDocumentResponse();
        dto.setDocumentId(d.getDocumentId());
        dto.setName(d.getName());
        dto.setDescription(d.getDescription());
        dto.setFileName(d.getFileName());
        dto.setFileType(d.getFileType());
        dto.setFileSizeKb(d.getFileSizeKb());
        dto.setUploadedByName(d.getUploadedByName());
        dto.setUploadedDate(d.getCreatedAt());
        dto.setLastUpdated(d.getUpdatedAt());
        dto.setShared(d.getShareToken() != null && !d.getShareToken().isBlank());
        dto.setShareToken(d.getShareToken());
        return dto;
    }

    /** Small carrier for a resolved file plus the metadata a controller needs to serve it. */
    public record FileHandle(Path path, String originalName, String fileType) {
    }
}
