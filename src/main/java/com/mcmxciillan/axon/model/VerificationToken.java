package com.mcmxciillan.axon.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "verification_tokens", indexes = {
        @Index(name = "idx_verif_email", columnList = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VerificationToken {
    @Id
    private UUID id;
    private String email;
    private String token; // opaque
    private String type; // verify | reset
    @CreationTimestamp
    private Instant createdAt;
    private Instant expiresAt;
    private Instant usedAt;
}
