package com.mcmxciillan.axon.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.config.AttachmentProperties;
import com.mcmxciillan.axon.model.CaseAttachment;
import com.mcmxciillan.axon.repository.CaseAttachmentRepository;
import com.mcmxciillan.axon.service.storage.StorageService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final CaseAttachmentRepository attachments;
    private final StorageService storage;
    private final AuditService audit;
    private final AntivirusScanner antivirus;
    private final AttachmentProperties props;

    @Transactional
    public CaseAttachment upload(String caseId, String filename, String contentType, byte[] bytes, String username)
            throws IOException {
        validateNameAndSize(filename, bytes);
        String effectiveContentType = resolveEffectiveContentType(filename, contentType, bytes);
        // Enforce allowlist on the effective type
        boolean allowed = props.getAllowedTypes().stream()
                .anyMatch(p -> matches(effectiveContentType, p.toLowerCase()));
        if (!allowed) {
            throw new IOException("Unsupported content type");
        }
        // Optional AV scan hook with effective content type
        try {
            antivirus.scan(bytes, filename, effectiveContentType);
        } catch (RuntimeException ex) {
            throw new IOException(ex.getMessage() != null ? ex.getMessage() : "Malware detected");
        }
        String checksum = StorageService.sha256(new ByteArrayInputStream(bytes));
        String storageKey = storage.save(new ByteArrayInputStream(bytes), filename);
        String persistedType = props.isPersistSniffedType() ? effectiveContentType : contentType.toLowerCase();
        CaseAttachment att = CaseAttachment.of(caseId, filename, persistedType, bytes.length, storageKey, checksum,
                username);
        CaseAttachment saved = attachments.save(att);
        audit.addEvent(username, "ATTACHMENT_UPLOAD", "CASE", caseId, null);
        return saved;
    }

    public Resource download(String storageKey) {
        return storage.load(storageKey);
    }

    private void validateNameAndSize(String filename, byte[] bytes) throws IOException {
        if (filename == null || filename.isBlank()) {
            throw new IOException("Invalid filename");
        }
        if (filename.length() > 255) {
            throw new IOException("Filename too long");
        }
        if (bytes == null || bytes.length == 0) {
            throw new IOException("Empty file");
        }
        if (bytes.length > props.getMaxBytes()) {
            throw new IOException("File too large");
        }
    }

    private String resolveEffectiveContentType(String filename, String contentType, byte[] bytes) throws IOException {
        if (contentType == null || contentType.isBlank()) {
            throw new IOException("Missing content type");
        }
        String ct = contentType.toLowerCase();
        String sniffed = null;
        if (props.isSniffContentType()) {
            try {
                org.apache.tika.Tika tika = new org.apache.tika.Tika();
                sniffed = tika.detect(bytes, filename);
                if (sniffed != null)
                    sniffed = sniffed.toLowerCase();
            } catch (Exception _) {
                // Non-fatal; continue with provided contentType
            }
        }
        if (sniffed != null && props.isRejectOnTypeMismatch() && !matches(ct, sniffed)) {
            throw new IOException("Content type mismatch");
        }
        return sniffed != null ? sniffed : ct;
    }

    private boolean matches(String contentType, String pattern) {
        if (pattern.endsWith("/*")) {
            String prefix = pattern.substring(0, pattern.length() - 2);
            return contentType.startsWith(prefix + "/");
        }
        return contentType.equals(pattern);
    }
}
