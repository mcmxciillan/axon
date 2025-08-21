package com.mcmxciillan.axon.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.RefreshToken;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    long deleteByUserEmailOrExpiresAtBefore(String userEmail, Instant before);

    List<RefreshToken> findByUserEmailIgnoreCase(String userEmail);
}
