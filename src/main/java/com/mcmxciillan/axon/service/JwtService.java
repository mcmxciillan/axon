package com.mcmxciillan.axon.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
    private static final String CLAIM_ROLES = "roles";
    @Value("${app.jwt.enabled:false}")
    private boolean enabled;

    @Value("${app.jwt.secret:change-me-change-me-change-me-change-me}")
    private String secret;

    @Value("${app.jwt.ttl-seconds:900}")
    private long ttlSeconds; // default 15 minutes for access tokens

    public boolean isEnabled() {
        return enabled;
    }

    private javax.crypto.SecretKey key() {
        // Accept base64 secrets; otherwise derive a 256-bit key from the provided
        // secret (SHA-256)
        byte[] keyBytes;
        String s = secret == null ? "" : secret.trim();
        try {
            // Try base64 decode first
            keyBytes = Decoders.BASE64.decode(s);
        } catch (Exception ignored) {
            keyBytes = s.getBytes(StandardCharsets.UTF_8);
        }
        // Ensure minimum 256-bit length for HS256
        if (keyBytes.length < 32) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                keyBytes = md.digest(keyBytes);
            } catch (Exception ignored) {
                // Fallback: repeat/pad to 32 bytes (very unlikely path)
                byte[] padded = new byte[32];
                for (int i = 0; i < padded.length; i++)
                    padded[i] = keyBytes[i % keyBytes.length];
                keyBytes = padded;
            }
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String create(Map<String, Object> payload) {
        String sub = String.valueOf(payload.getOrDefault("sub", ""));
        Object roles = payload.getOrDefault(CLAIM_ROLES, "");
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(sub)
                .claim(CLAIM_ROLES, roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key(), Jwts.SIG.HS256)
                .compact();
    }

    public boolean validate(String token) {
        try {
            Jwts.parser().verifyWith(key()).build().parseSignedClaims(token);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public String subject(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
            return c.getSubject();
        } catch (Exception ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> roles(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
            Object r = c.get(CLAIM_ROLES);
            if (r == null)
                return List.of();
            if (r instanceof List<?>)
                return ((List<?>) r).stream().map(Object::toString).toList();
            String s = r.toString();
            if (s.isBlank())
                return List.of();
            return java.util.Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
        } catch (Exception ignored) {
            return List.of();
        }
    }
}
