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
@Table(name = "audit_events", indexes = {
        @Index(name = "idx_audit_object", columnList = "objectType,objectId"),
        @Index(name = "idx_audit_time", columnList = "at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuditEvent {
    @Id
    private String id;

    @Column(nullable = false)
    private String actor; // username

    @Column(nullable = false)
    private String action; // e.g., CASE_CREATE, CASE_READ, NOTE_ADD

    @Column(nullable = false)
    private String objectType; // e.g., CASE, NOTE

    @Column(nullable = false)
    private String objectId;

    private String reason; // optional

    @Column(nullable = false)
    private Instant at = Instant.now();

    public static AuditEvent of(String actor, String action, String objectType, String objectId, String reason) {
        AuditEvent e = new AuditEvent();
        e.id = UUID.randomUUID().toString();
        e.actor = actor;
        e.action = action;
        e.objectType = objectType;
        e.objectId = objectId;
        e.reason = reason;
        e.at = Instant.now();
        return e;
    }
}
