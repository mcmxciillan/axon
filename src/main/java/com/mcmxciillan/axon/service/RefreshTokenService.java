package com.mcmxciillan.axon.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.RefreshToken;
import com.mcmxciillan.axon.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final RefreshTokenRepository repo;

    @Value("${app.jwt.refresh.ttl-seconds:1209600}") // 14 days
    private long refreshTtlSeconds;

    private static final SecureRandom RNG = new SecureRandom();

    public String issueRawToken(String userEmail) {
        byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        String raw = HexFormat.of().formatHex(bytes);
        String hash = sha256(raw);
        Instant now = Instant.now();
        RefreshToken rt = new RefreshToken(UUID.randomUUID(), userEmail.toLowerCase(), hash, now,
                now.plusSeconds(refreshTtlSeconds), false, null);
        repo.save(rt);
        return raw;
    }

    public Optional<RefreshToken> findValidByRawToken(String raw) {
        return repo.findByTokenHash(sha256(raw))
                .filter(rt -> !rt.isRevoked() && rt.getExpiresAt().isAfter(Instant.now()));
    }

    @Transactional
    public Optional<String> rotate(String raw, String userEmail) {
        Optional<RefreshToken> existing = findValidByRawToken(raw)
                .filter(rt -> rt.getUserEmail().equalsIgnoreCase(userEmail));
        if (existing.isEmpty())
            return Optional.empty();
        RefreshToken current = existing.get();
        current.setRevoked(true);
        String newRaw = issueRawToken(userEmail);
        current.setReplacedByTokenHash(sha256(newRaw));
        repo.save(current);
        return Optional.of(newRaw);
    }

    public void revokeAllForUser(String userEmail) {
        repo.findAll().stream()
                .filter(rt -> rt.getUserEmail().equalsIgnoreCase(userEmail))
                .forEach(rt -> {
                    rt.setRevoked(true);
                    repo.save(rt);
                });
    }

    public List<RefreshToken> listForUser(String userEmail) {
        return repo.findByUserEmailIgnoreCase(userEmail);
    }

    public boolean revokeById(UUID id, String userEmail) {
        return repo.findById(id).map(rt -> {
            if (!rt.getUserEmail().equalsIgnoreCase(userEmail))
                return false;
            rt.setRevoked(true);
            repo.save(rt);
            return true;
        }).orElse(false);
    }

    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
