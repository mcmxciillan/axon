package com.mcmxciillan.axon.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.attachments")
public class AttachmentProperties {
    /** Default 10 MB */
    private long maxBytes = 10L * 1024 * 1024;
    /** Allowlist of MIME types; supports simple wildcards like image/* */
    private List<String> allowedTypes = List.of("text/*", "application/pdf", "image/*");
    /** Enable Apache Tika content-type sniffing */
    private boolean sniffContentType = true;
    /** If true, reject when client-reported and sniffed types conflict */
    private boolean rejectOnTypeMismatch = true;
    /**
     * If true, persist the sniffed type (when available); otherwise keep the
     * client-provided type
     */
    private boolean persistSniffedType = true;

    // Simple per-user rate limits (tokens per minute)
    private long uploadsPerMinute = 20;
    private long downloadsPerMinute = 60;
}
