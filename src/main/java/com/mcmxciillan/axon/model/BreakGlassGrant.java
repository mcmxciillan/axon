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
@Table(name = "break_glass_grants", indexes = @Index(name = "idx_bg_case_user", columnList = "caseId,username"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BreakGlassGrant {
    @Id
    private String id; // UUID

    @Column(nullable = false)
    private String caseId;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false, length = 2000)
    private String reason;

    @Column(nullable = false)
    private Instant grantedAt = Instant.now();

    @Column(nullable = false)
    private Instant expiresAt;

    public static BreakGlassGrant create(String caseId, String username, String reason, Instant expiresAt) {
        BreakGlassGrant g = new BreakGlassGrant();
        g.id = UUID.randomUUID().toString();
        g.caseId = caseId;
        g.username = username;
        g.reason = reason;
        g.grantedAt = Instant.now();
        g.expiresAt = expiresAt;
        return g;
    }
}
