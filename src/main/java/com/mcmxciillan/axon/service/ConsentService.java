package com.mcmxciillan.axon.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.CaseConsent;
import com.mcmxciillan.axon.model.CaseMember;
import com.mcmxciillan.axon.model.CaseMemberId;
import com.mcmxciillan.axon.model.CaseRole;
import com.mcmxciillan.axon.repository.CaseConsentRepository;
import com.mcmxciillan.axon.repository.CaseMemberRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ConsentService {

    private final CaseConsentRepository consents;
    private final CaseMemberRepository members;
    private final AuditService audit;

    @Value("${app.cases.require-consent:false}")
    private boolean requireConsent;

    private final BreakGlassService breakGlass;

    public boolean isConsentSatisfied(String caseId) {
        if (!requireConsent)
            return true;
        // consent or an active break-glass grant by any member
        return consents.findTop1ByCaseIdAndRevokedAtIsNullOrderByEffectiveAtDesc(caseId).isPresent();
    }

    public boolean isConsentSatisfiedForUser(String caseId, String username) {
        if (!requireConsent)
            return true;
        if (isConsentSatisfied(caseId))
            return true;
        return breakGlass.hasActiveGrant(caseId, username);
    }

    @Transactional
    public CaseConsent grant(String caseId, String actor, String scope) {
        CaseMember m = members.findById(new CaseMemberId(caseId, actor)).orElse(null);
        if (m == null || m.getRole() != CaseRole.OWNER)
            throw new SecurityException("forbidden");
        CaseConsent c = CaseConsent.grant(caseId, actor, scope == null ? "case:read,case:write" : scope);
        CaseConsent saved = consents.save(c);
        audit.addEvent(actor, "CONSENT_GRANT", "CASE", caseId, null);
        return saved;
    }

    @Transactional
    public CaseConsent revoke(String caseId, String actor) {
        CaseMember m = members.findById(new CaseMemberId(caseId, actor)).orElse(null);
        if (m == null || m.getRole() != CaseRole.OWNER)
            throw new SecurityException("forbidden");
        CaseConsent c = consents.findTop1ByCaseIdAndRevokedAtIsNullOrderByEffectiveAtDesc(caseId)
                .orElseThrow(() -> new IllegalStateException("no active consent"));
        c.setRevokedAt(java.time.Instant.now());
        CaseConsent saved = consents.save(c);
        audit.addEvent(actor, "CONSENT_REVOKE", "CASE", caseId, null);
        return saved;
    }
}
