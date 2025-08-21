package com.mcmxciillan.axon.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.mcmxciillan.axon.model.UserAccount;
import com.mcmxciillan.axon.repository.UserAccountRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final UserAccountRepository repo;
    private final PasswordEncoder passwordEncoder;
    @org.springframework.beans.factory.annotation.Value("${app.auth.lockout.threshold:5}")
    private int lockoutThreshold;
    @org.springframework.beans.factory.annotation.Value("${app.auth.lockout.window-seconds:300}")
    private long lockoutWindowSeconds;
    @org.springframework.beans.factory.annotation.Value("${app.auth.lockout.duration-seconds:900}")
    private long lockoutDurationSeconds;

    public UserAccount register(String name, String email, String rawPassword) {
        if (repo.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("email in use");
        }
        UserAccount u = new UserAccount();
        u.setName(name);
        // best-effort split if caller still passes full name
        if (u.getFirstName() == null && u.getLastName() == null && name != null) {
            String[] parts = name.trim().split("\\s+", 2);
            if (parts.length > 0)
                u.setFirstName(parts[0]);
            if (parts.length > 1)
                u.setLastName(parts[1]);
        }
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRoles("USER");
        u.setVerified(false);
        return repo.save(u);
    }

    public UserAccount register(String firstName, String lastName, String email, String rawPassword) {
        // Overload used by controller to set separate names explicitly
        String full = ((firstName == null ? "" : firstName.trim()) + " " + (lastName == null ? "" : lastName.trim()))
                .trim();
        UserAccount u = register(full, email, rawPassword);
        u.setFirstName(firstName);
        u.setLastName(lastName);
        return repo.save(u);
    }

    public Optional<UserAccount> findByEmail(String email) {
        return repo.findByEmail(email.toLowerCase());
    }

    public boolean isLocked(UserAccount u) {
        Instant now = Instant.now();
        Instant lockedUntil = u.getLockedUntil();
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public long lockedSecondsRemaining(UserAccount u) {
        Instant lockedUntil = u.getLockedUntil();
        if (lockedUntil == null)
            return 0;
        long seconds = java.time.Duration.between(Instant.now(), lockedUntil).toSeconds();
        return Math.max(0, seconds);
    }

    public void recordFailedLogin(UserAccount u) {
        Instant now = Instant.now();
        Instant last = u.getLastFailedLoginAt();
        Integer count = u.getFailedLoginCount() == null ? 0 : u.getFailedLoginCount();
        // Reset window if outside
        if (last == null || Duration.between(last, now).toSeconds() > lockoutWindowSeconds) {
            count = 0;
        }
        count++;
        u.setFailedLoginCount(count);
        u.setLastFailedLoginAt(now);
        if (count >= lockoutThreshold) {
            u.setLockedUntil(now.plusSeconds(lockoutDurationSeconds));
            // reset counter after lock to avoid immediate re-lock after unlock
            u.setFailedLoginCount(0);
        }
        repo.save(u);
    }

    public void clearFailedLogins(UserAccount u) {
        u.setFailedLoginCount(0);
        u.setLastFailedLoginAt(null);
        u.setLockedUntil(null);
        repo.save(u);
    }

    public UserAccount verify(String email) {
        UserAccount u = repo.findByEmail(email.toLowerCase()).orElseThrow();
        u.setVerified(true);
        return repo.save(u);
    }

    public UserAccount updateProfile(String email, String bio, String state, String license) {
        UserAccount u = repo.findByEmail(email.toLowerCase()).orElseThrow();
        u.setBio(bio);
        u.setStateOfLicensure(state);
        u.setLicenseNumber(license);
        return repo.save(u);
    }

    public UserAccount applyClinicianRole(String email, String state, String license) {
        if (email == null || email.isBlank())
            throw new IllegalArgumentException("email required");
        if (state == null || !state.matches("[A-Za-z]{2}"))
            throw new IllegalArgumentException("invalid state");
        if (license == null || license.isBlank())
            throw new IllegalArgumentException("invalid license");
        UserAccount u = repo.findByEmail(email.toLowerCase()).orElseThrow();
        // Merge roles to include CLINICIAN
        String rolesCsv = u.getRoles() == null ? "" : u.getRoles();
        java.util.Set<String> roles = new java.util.LinkedHashSet<>();
        for (String r : rolesCsv.split(",")) {
            String t = r.trim();
            if (!t.isEmpty())
                roles.add(t.toUpperCase());
        }
        roles.add("USER");
        roles.add("CLINICIAN");
        u.setRoles(String.join(",", roles));
        u.setStateOfLicensure(state.toUpperCase());
        u.setLicenseNumber(license);
        return repo.save(u);
    }

    public boolean changePassword(String email, String currentRaw, String nextRaw) {
        if (email == null || email.isBlank())
            return false;
        UserAccount u = repo.findByEmail(email.toLowerCase()).orElseThrow();
        if (currentRaw == null || !passwordEncoder.matches(currentRaw, u.getPasswordHash())) {
            throw new IllegalArgumentException("invalid current password");
        }
        u.setPasswordHash(passwordEncoder.encode(nextRaw));
        u.setFailedLoginCount(0);
        u.setLastFailedLoginAt(null);
        repo.save(u);
        return true;
    }

    public void setPasswordDirect(String email, String newRawPassword) {
        UserAccount u = repo.findByEmail(email.toLowerCase()).orElseThrow();
        u.setPasswordHash(passwordEncoder.encode(newRawPassword));
        u.setFailedLoginCount(0);
        u.setLastFailedLoginAt(null);
        repo.save(u);
    }
}
