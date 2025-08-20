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
@Table(name = "case_consents", indexes = @Index(name = "idx_case_consents_case", columnList = "caseId"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CaseConsent {
    @Id
    private String id; // UUID

    @Column(nullable = false)
    private String caseId;

    @Column(nullable = false)
    private String grantedBy; // username who recorded the consent

    @Column(nullable = false)
    private String scope; // free-text or code, e.g., "case:read,case:write"

    @Column(nullable = false)
    private Instant effectiveAt = Instant.now();

    private Instant revokedAt; // nullable if still active

    public static CaseConsent grant(String caseId, String grantedBy, String scope) {
        CaseConsent c = new CaseConsent();
        c.id = UUID.randomUUID().toString();
        c.caseId = caseId;
        c.grantedBy = grantedBy;
        c.scope = scope;
        c.effectiveAt = Instant.now();
        return c;
    }
}
