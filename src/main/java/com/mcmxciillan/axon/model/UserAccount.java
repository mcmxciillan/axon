package com.mcmxciillan.axon.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user_accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String name;

    @Column
    private String firstName;

    @Column
    private String lastName;

    // Comma-separated roles, e.g. "USER" or "CLINICIAN"
    @Column(nullable = false)
    private String roles = "USER";

    private String stateOfLicensure;
    private String licenseNumber;

    private boolean verified;

    private String bio;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    // Authentication guardrails
    @Column
    private Integer failedLoginCount;

    @Column
    private Instant lastFailedLoginAt;

    @Column
    private Instant lockedUntil;
}
