package com.mcmxciillan.axon.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "navigator_entries")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NavigatorEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String insurer; // e.g., "Blue Cross NC"

    @Column
    private String plan; // optional plan name

    @Column(nullable = false, length = 2)
    private String state; // 2-letter

    @Column
    private String phone;

    @Column
    private String url;

    @Lob
    private String notes;

    public enum Status {
        PENDING, APPROVED, REJECTED
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private String createdByEmail;

    @Column
    private Instant decidedAt;

    @Column
    private String decidedBy; // moderator username/email
}
