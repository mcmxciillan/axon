package com.mcmxciillan.axon.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.CaseConsent;

public interface CaseConsentRepository extends JpaRepository<CaseConsent, String> {
    Optional<CaseConsent> findTop1ByCaseIdAndRevokedAtIsNullOrderByEffectiveAtDesc(String caseId);
}
