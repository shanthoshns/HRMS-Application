package com.meganar.hrms.service;

import com.meganar.hrms.exception.InvalidOperationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    /** Only résumé document formats are accepted. */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final Path documentsDir;

    public FileStorageService(@Value("${app.upload.documents-dir}") String documentsDir) {
        this.documentsDir = Paths.get(documentsDir).toAbsolutePath().normalize();
    }

    /**
     * Stores an uploaded résumé under the configured documents directory and returns the
     * stored file name (not the full path). The name is randomised so two applicants can
     * upload "resume.pdf" without collision, and the original name never touches the disk
     * path (avoids path-traversal via a crafted filename).
     */
    public String storeResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidOperationException("Resume file is required");
        }

        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidOperationException("Resume must be a PDF or Word document (.pdf, .doc, .docx)");
        }

        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType)
                && !contentType.startsWith("application/octet-stream")) {
            throw new InvalidOperationException("Unsupported file type: " + contentType);
        }

        String storedName = "resume_" + UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(documentsDir);
            Path target = documentsDir.resolve(storedName).normalize();
            // Defence in depth: refuse anything that would escape the documents directory.
            if (!target.getParent().equals(documentsDir)) {
                throw new InvalidOperationException("Invalid file path");
            }
            file.transferTo(target);
        } catch (IOException e) {
            throw new InvalidOperationException("Could not store the resume file");
        }
        return storedName;
    }

    /** Resolves a stored file name back to a readable path, guarding against traversal. */
    public Path resolveStored(String storedName) {
        if (storedName == null || storedName.isBlank()) {
            throw new InvalidOperationException("No file recorded");
        }
        Path resolved = documentsDir.resolve(storedName).normalize();
        if (!resolved.getParent().equals(documentsDir) || !Files.exists(resolved)) {
            throw new InvalidOperationException("File not found");
        }
        return resolved;
    }

    /**
     * Stores an uploaded policy document (PDF / DOC / DOCX) and returns the stored file
     * name. Same validation and traversal guards as résumé storage, different prefix.
     */
    public String storePolicyDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidOperationException("A document file is required");
        }

        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidOperationException("Document must be a PDF or Word file (.pdf, .doc, .docx)");
        }

        String storedName = "policy_" + UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(documentsDir);
            Path target = documentsDir.resolve(storedName).normalize();
            if (!target.getParent().equals(documentsDir)) {
                throw new InvalidOperationException("Invalid file path");
            }
            file.transferTo(target);
        } catch (IOException e) {
            throw new InvalidOperationException("Could not store the document file");
        }
        return storedName;
    }

    /**
     * Stores a leave supporting document (medical/other certificate). Accepts the same
     * document types as policy files plus common image scans, since certificates are
     * frequently photographed.
     */
    public String storeCertificate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidOperationException("A certificate file is required for leaves longer than 3 days");
        }
        String extension = extensionOf(file.getOriginalFilename());
        java.util.Set<String> allowed = java.util.Set.of("pdf", "doc", "docx", "jpg", "jpeg", "png");
        if (!allowed.contains(extension)) {
            throw new InvalidOperationException(
                    "Certificate must be a PDF, Word or image file (.pdf, .doc, .docx, .jpg, .png)");
        }
        String storedName = "leavecert_" + UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(documentsDir);
            Path target = documentsDir.resolve(storedName).normalize();
            if (!target.getParent().equals(documentsDir)) {
                throw new InvalidOperationException("Invalid file path");
            }
            file.transferTo(target);
        } catch (IOException e) {
            throw new InvalidOperationException("Could not store the certificate file");
        }
        return storedName;
    }

    /** The lower-case extension of a stored/original file name (e.g. "pdf"). */
    public String extensionOf(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    /**
     * Deletes a stored file from disk. Best-effort: a missing file is not an error
     * (the metadata row is being removed regardless), but traversal is still refused.
     */
    public void deleteStored(String storedName) {
        if (storedName == null || storedName.isBlank()) return;
        Path resolved = documentsDir.resolve(storedName).normalize();
        if (!resolved.getParent().equals(documentsDir)) {
            throw new InvalidOperationException("Invalid file path");
        }
        try {
            Files.deleteIfExists(resolved);
        } catch (IOException e) {
            throw new InvalidOperationException("Could not delete the document file");
        }
    }
}
