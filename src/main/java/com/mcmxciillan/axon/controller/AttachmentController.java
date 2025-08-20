package com.mcmxciillan.axon.controller;

import java.io.IOException;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.CaseAttachment;
import com.mcmxciillan.axon.repository.CaseAttachmentRepository;
import com.mcmxciillan.axon.service.AttachmentService;
import com.mcmxciillan.axon.service.AuditService;
import com.mcmxciillan.axon.service.CaseService;
import com.mcmxciillan.axon.service.ConsentService;
import com.mcmxciillan.axon.service.RateLimiterService;
import com.mcmxciillan.axon.config.AttachmentProperties;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cases/{id}/attachments")
@RequiredArgsConstructor
public class AttachmentController {
    private static final String HDR_RATE_LIMIT = "X-RateLimit-Limit";
    private static final String HDR_RATE_REMAINING = "X-RateLimit-Remaining";

    private final AttachmentService attachmentService;
    private final CaseService caseService;
    private final ConsentService consentService;
    private final CaseAttachmentRepository caseAttachments;
    private final AuditService audit;
    private final RateLimiterService rateLimiter;
    private final AttachmentProperties attachmentProps;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> upload(@PathVariable("id") String caseId, @RequestBody UploadReq req,
            Authentication auth) throws IOException {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // Rate limit uploads per user
        String uploadKey = "upload:" + auth.getName();
        var upProbe = rateLimiter.consume(uploadKey, 1, attachmentProps.getUploadsPerMinute(),
                java.time.Duration.ofMinutes(1));
        if (!upProbe.isAllowed()) {
            HttpHeaders h = new HttpHeaders();
            h.add("Retry-After", String.valueOf(upProbe.getRetryAfterSeconds()));
            h.add(HDR_RATE_LIMIT, String.valueOf(attachmentProps.getUploadsPerMinute()));
            h.add(HDR_RATE_REMAINING, "0");
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).headers(h).body("rate limit exceeded");
        }
        if (!caseService.canAccess(caseId, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (!consentService.isConsentSatisfiedForUser(caseId, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            CaseAttachment att = attachmentService.upload(caseId, req.filename, req.contentType, req.bytes,
                    auth.getName());
            HttpHeaders h = new HttpHeaders();
            h.add(HDR_RATE_LIMIT, String.valueOf(attachmentProps.getUploadsPerMinute()));
            h.add(HDR_RATE_REMAINING, String.valueOf(upProbe.getRemaining()));
            return ResponseEntity.status(HttpStatus.CREATED).headers(h).body(att);
        } catch (IOException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ex.getMessage());
        }
    }

    @GetMapping
    public ResponseEntity<Object> list(@PathVariable("id") String caseId, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!caseService.canAccess(caseId, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (!consentService.isConsentSatisfiedForUser(caseId, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        var list = caseAttachments.findTop10ByCaseIdOrderByUploadedAtDesc(caseId);
        audit.addEvent(auth.getName(), "ATTACHMENT_LIST", "CASE", caseId, null);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{attId}")
    public ResponseEntity<Resource> download(@PathVariable("id") String caseId, @PathVariable("attId") String attId,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // Rate limit downloads per user
        String dlKey = "download:" + auth.getName();
        var dlProbe = rateLimiter.consume(dlKey, 1, attachmentProps.getDownloadsPerMinute(),
                java.time.Duration.ofMinutes(1));
        if (!dlProbe.isAllowed()) {
            HttpHeaders h = new HttpHeaders();
            h.add("Retry-After", String.valueOf(dlProbe.getRetryAfterSeconds()));
            h.add(HDR_RATE_LIMIT, String.valueOf(attachmentProps.getDownloadsPerMinute()));
            h.add(HDR_RATE_REMAINING, "0");
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).headers(h).build();
        }
        if (!caseService.canAccess(caseId, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (!consentService.isConsentSatisfiedForUser(caseId, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return caseAttachments.findById(attId)
                .filter(a -> a.getCaseId().equals(caseId))
                .map(a -> {
                    Resource r = attachmentService.download(a.getStorageKey());
                    audit.addEvent(auth.getName(), "ATTACHMENT_DOWNLOAD", "CASE", caseId, null);
                    HttpHeaders h = new HttpHeaders();
                    h.add(HDR_RATE_LIMIT, String.valueOf(attachmentProps.getDownloadsPerMinute()));
                    h.add(HDR_RATE_REMAINING, String.valueOf(dlProbe.getRemaining()));
                    return ResponseEntity.ok().headers(h)
                            .contentType(MediaType.parseMediaType(a.getContentType()))
                            .contentLength(a.getSize())
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.getFilename() + "\"")
                            .body(r);
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @Data
    public static class UploadReq {
        private String filename;
        private String contentType;
        private byte[] bytes;
    }
}
