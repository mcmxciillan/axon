package com.mcmxciillan.axon.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.BreakGlassGrant;
import com.mcmxciillan.axon.model.CaseMember;
import com.mcmxciillan.axon.model.CaseMemberId;
import com.mcmxciillan.axon.repository.BreakGlassRepository;
import com.mcmxciillan.axon.repository.CaseMemberRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BreakGlassService {

    private final BreakGlassRepository breaks;
    private final CaseMemberRepository members;
    private final AuditService audit;

    @Value("${app.cases.break-glass.duration-mins:30}")
    private long durationMins;

    public boolean hasActiveGrant(String caseId, String username) {
        return breaks.existsByCaseIdAndUsernameAndExpiresAtAfter(caseId, username, Instant.now());
    }

    @Transactional
    public BreakGlassGrant grant(String caseId, String actor, String reason) {
        // Only members can request break-glass; reason required
        CaseMember m = members.findById(new CaseMemberId(caseId, actor)).orElse(null);
        if (m == null || reason == null || reason.isBlank())
            throw new SecurityException("forbidden");
        Instant expires = Instant.now().plus(Duration.ofMinutes(durationMins));
        BreakGlassGrant g = BreakGlassGrant.create(caseId, actor, reason, expires);
        BreakGlassGrant saved = breaks.save(g);
        audit.addEvent(actor, "BREAK_GLASS_GRANT", "CASE", caseId, reason);
        return saved;
    }
}
