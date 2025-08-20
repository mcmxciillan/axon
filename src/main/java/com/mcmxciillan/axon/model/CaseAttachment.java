package com.mcmxciillan.axon.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "case_attachments", indexes = @Index(name = "idx_case_attachments_case", columnList = "caseId"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CaseAttachment {
    @Id
    private String id; // UUID

    @Column(nullable = false)
    private String caseId;

    @Column(nullable = false)
    private String filename;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private long size;

    @Column(nullable = false, unique = true)
    private String storageKey;

    @Column(nullable = false, length = 128)
    private String checksum; // sha256 hex

    @Column(nullable = false)
    private String uploadedBy;

    @Column(nullable = false)
    private Instant uploadedAt = Instant.now();

    public static CaseAttachment of(String caseId, String filename, String contentType, long size, String storageKey,
            String checksum, String uploadedBy) {
        CaseAttachment a = new CaseAttachment();
        a.id = UUID.randomUUID().toString();
        a.caseId = caseId;
        a.filename = filename;
        a.contentType = contentType;
        a.size = size;
        a.storageKey = storageKey;
        a.checksum = checksum;
        a.uploadedBy = uploadedBy;
        a.uploadedAt = Instant.now();
        return a;
    }
}
