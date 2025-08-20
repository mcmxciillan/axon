package com.mcmxciillan.axon.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.UserAccount;
import com.mcmxciillan.axon.model.VerificationToken;
import com.mcmxciillan.axon.repository.UserAccountRepository;
import com.mcmxciillan.axon.repository.VerificationTokenRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class VerificationService {
    private final VerificationTokenRepository tokens;
    private final UserAccountRepository users;

    public String issue(String email, Duration ttl) {
        return issue(email, ttl, "verify");
    }

    public String issue(String email, Duration ttl, String type) {
        String opaque = UUID.randomUUID().toString().replace("-", "");
        VerificationToken t = new VerificationToken(UUID.randomUUID(), email.toLowerCase(), opaque,
                type, null, Instant.now().plus(ttl), null);
        tokens.save(t);
        return opaque;
    }

    @Transactional
    public boolean confirm(String token) {
        Optional<VerificationToken> t = tokens.findByToken(token);
        if (t.isEmpty())
            return false;
        VerificationToken vt = t.get();
        if (vt.getUsedAt() != null)
            return false;
        if (vt.getExpiresAt() != null && vt.getExpiresAt().isBefore(Instant.now()))
            return false;
        UserAccount u = users.findByEmail(vt.getEmail()).orElse(null);
        if (u == null)
            return false;
        if ("verify".equals(vt.getType())) {
            u.setVerified(true);
            users.save(u);
        }
        vt.setUsedAt(Instant.now());
        tokens.save(vt);
        return true;
    }

    public Optional<String> emailForToken(String token) {
        return tokens.findByToken(token)
                .filter(vt -> vt.getUsedAt() == null)
                .filter(vt -> vt.getExpiresAt() == null || vt.getExpiresAt().isAfter(Instant.now()))
                .map(VerificationToken::getEmail);
    }

    @Transactional
    public Optional<String> consume(String token, String expectedType) {
        return tokens.findByToken(token)
                .filter(vt -> vt.getUsedAt() == null)
                .filter(vt -> vt.getExpiresAt() == null || vt.getExpiresAt().isAfter(Instant.now()))
                .filter(vt -> expectedType == null || expectedType.equals(vt.getType()))
                .map(vt -> {
                    vt.setUsedAt(Instant.now());
                    tokens.save(vt);
                    return vt.getEmail();
                });
    }
}
