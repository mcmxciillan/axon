package com.mcmxciillan.axon.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.BreakGlassGrant;

public interface BreakGlassRepository extends JpaRepository<BreakGlassGrant, String> {
    boolean existsByCaseIdAndUsernameAndExpiresAtAfter(String caseId, String username, Instant now);
}
