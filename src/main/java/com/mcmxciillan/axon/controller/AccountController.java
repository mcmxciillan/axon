package com.mcmxciillan.axon.controller;

import java.net.URI;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.UserAccount;
import com.mcmxciillan.axon.service.AccountService;
import com.mcmxciillan.axon.service.JwtService;
import com.mcmxciillan.axon.service.RefreshTokenService;
import com.mcmxciillan.axon.service.RateLimiterService;
import com.mcmxciillan.axon.service.VerificationService;
import com.mcmxciillan.axon.service.EmailService;

import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AccountController {
    private static final String JWT_COOKIE = "AXON_JWT";
    private static final String REFRESH_COOKIE = "AXON_REFRESH";
    private static final String HEADER_SET_COOKIE = "Set-Cookie";
    private static final String HEADER_RETRY_AFTER = "Retry-After";
    private static final String AUTH_PATH = "/auth";
    private static final String KEY_REASON = "reason";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLES = "roles";
    private static final String REASON_RATE_LIMITED = "rate_limited";
    private static final String KEY_TOKEN = "token";
    private static final String MSG_WEAK_PASSWORD = "weak password";
    private final AccountService accounts;
    private final JwtService jwt;
    private final PasswordEncoder encoder;
    private final RefreshTokenService refreshTokens;
    private final RateLimiterService rateLimiter;
    private final VerificationService verification;
    private final EmailService emailService;
    @org.springframework.beans.factory.annotation.Value("${app.jwt.cookie.secure:false}")
    private boolean cookieSecure;
    @org.springframework.beans.factory.annotation.Value("${app.jwt.cookie.samesite:Lax}")
    private String cookieSameSite; // Lax, Strict, None
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.login.capacity:10}")
    private long loginCapacity;
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.login.window-seconds:60}")
    private long loginWindowSeconds;
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.refresh.capacity:20}")
    private long refreshCapacity;
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.refresh.window-seconds:60}")
    private long refreshWindowSeconds;
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.reset.capacity:5}")
    private long resetRequestCapacity;
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.reset.window-seconds:300}")
    private long resetRequestWindowSeconds;
    @org.springframework.beans.factory.annotation.Value("${app.auth.reset.ttl-seconds:7200}")
    private long resetTtlSeconds;
    @org.springframework.beans.factory.annotation.Value("${app.auth.password.min-length:8}")
    private int passwordMinLength;
    @org.springframework.beans.factory.annotation.Value("${app.auth.password.regex:}")
    private String passwordRegex;
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.verify.capacity:5}")
    private long verifyRequestCapacity;
    @org.springframework.beans.factory.annotation.Value("${app.auth.ratelimit.verify.window-seconds:300}")
    private long verifyRequestWindowSeconds;
    @org.springframework.beans.factory.annotation.Value("${app.auth.return-tokens-in-response:true}")
    private boolean returnTokensInResponse;

    @GetMapping("/sessions")
    public ResponseEntity<Object> listSessions(Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        var sessions = refreshTokens.listForUser(auth.getName()).stream()
                .map(rt -> Map.of(
                        "id", rt.getId(),
                        "createdAt", rt.getCreatedAt().toString(),
                        "expiresAt", rt.getExpiresAt().toString(),
                        "revoked", rt.isRevoked(),
                        "replaced", rt.getReplacedByTokenHash() != null))
                .toList();
        return ResponseEntity.ok(Map.of("sessions", sessions));
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Object> revokeSession(@PathVariable("id") java.util.UUID id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        boolean ok = refreshTokens.revokeById(id, auth.getName());
        if (!ok)
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("ok", false));
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/register")
    public ResponseEntity<Object> register(@RequestBody RegisterReq req) {
        try {
            // Basic server-side validation
            if (req == null)
                return ResponseEntity.badRequest().body("invalid payload");
            String email = req.getEmail() == null ? null : req.getEmail().trim();
            String password = req.getPassword();
            if (email == null || email.isBlank() || !email.contains("@")) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("invalid email");
            }
            if (!isPasswordStrong(password)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(MSG_WEAK_PASSWORD);
            }
            String first = req.getFirstName();
            String last = req.getLastName();
            UserAccount u;
            if ((first != null && !first.isBlank()) || (last != null && !last.isBlank())) {
                u = accounts.register(first, last, req.getEmail(), req.getPassword());
            } else {
                // fallback for clients still sending 'name'
                u = accounts.register(req.getName(), req.getEmail(), req.getPassword());
            }
            return ResponseEntity.created(URI.create("/auth/users/" + u.getId())).body(Map.of("id", u.getId()));
        } catch (IllegalArgumentException _) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("email in use");
        }
    }

    private boolean isPasswordStrong(String password) {
        return password != null
                && password.length() >= passwordMinLength
                && (passwordRegex == null || passwordRegex.isBlank()
                        || Pattern.compile(passwordRegex).matcher(password).matches());
    }

    @PostMapping("/login")
    public ResponseEntity<Object> login(@RequestBody LoginReq req, HttpServletResponse resp) {
        // Basic rate limit per email and IP
        String key = "login:" + (req.getEmail() == null ? "" : req.getEmail().toLowerCase());
        var rl = rateLimiter.consume(key, 1, loginCapacity, java.time.Duration.ofSeconds(loginWindowSeconds));
        if (!rl.isAllowed()) {
            return ResponseEntity.status(429)
                    .header(HEADER_RETRY_AFTER, String.valueOf(rl.getRetryAfterSeconds()))
                    .body(Map.of("ok", false, KEY_REASON, REASON_RATE_LIMITED));
        }
        return accounts.findByEmail(req.getEmail())
                .<ResponseEntity<Object>>map(u -> {
                    // Check lockout
                    if (accounts.isLocked(u)) {
                        long remaining = accounts.lockedSecondsRemaining(u);
                        return ResponseEntity.status(423) // Locked
                                .header(HEADER_RETRY_AFTER, String.valueOf(remaining))
                                .body(Map.of("ok", false, KEY_REASON, "account_locked", "retryAfterSeconds",
                                        remaining));
                    }
                    if (!encoder.matches(req.getPassword(), u.getPasswordHash())) {
                        accounts.recordFailedLogin(u);
                        if (accounts.isLocked(u)) {
                            long remainingAfter = accounts.lockedSecondsRemaining(u);
                            return ResponseEntity.status(423)
                                    .header(HEADER_RETRY_AFTER, String.valueOf(remainingAfter))
                                    .body(Map.of("ok", false, KEY_REASON, "account_locked", "retryAfterSeconds",
                                            remainingAfter));
                        }
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("invalid credentials");
                    }
                    // Success: clear failures
                    accounts.clearFailedLogins(u);
                    ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
                    if (jwt.isEnabled()) {
                        String token = jwt.create(Map.of("sub", u.getEmail(), KEY_ROLES, u.getRoles()));
                        ResponseCookie cookie = ResponseCookie.from(JWT_COOKIE, token)
                                .httpOnly(true)
                                .secure(cookieSecure)
                                .path("/")
                                .sameSite(cookieSameSite)
                                .build();
                        // Issue refresh token cookie (HttpOnly) for rotation
                        String refreshRaw = refreshTokens.issueRawToken(u.getEmail());
                        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE, refreshRaw)
                                .httpOnly(true)
                                .secure(cookieSecure)
                                .path(AUTH_PATH)
                                .sameSite(cookieSameSite)
                                .build();
                        builder.header(HEADER_SET_COOKIE, cookie.toString());
                        builder.header(HEADER_SET_COOKIE, refreshCookie.toString());
                    }
                    return builder.body(Map.of("ok", true));
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("invalid credentials"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Object> logout(HttpServletResponse resp) {
        ResponseCookie cookie = ResponseCookie.from(JWT_COOKIE, "")
                .maxAge(0)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .sameSite(cookieSameSite)
                .build();
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .maxAge(0)
                .httpOnly(true)
                .secure(cookieSecure)
                .path(AUTH_PATH)
                .sameSite(cookieSameSite)
                .build();
        return ResponseEntity.ok()
                .header(HEADER_SET_COOKIE, cookie.toString())
                .header(HEADER_SET_COOKIE, refreshCookie.toString())
                .body(Map.of("ok", true));
    }

    @PostMapping("/refresh")
    public ResponseEntity<Object> refresh(@RequestBody Map<String, String> body, HttpServletResponse resp) {
        // Rate limit per email
        String emailKey = "refresh:" + body.getOrDefault(KEY_EMAIL, "").toLowerCase();
        var rl = rateLimiter.consume(emailKey, 1, refreshCapacity, java.time.Duration.ofSeconds(refreshWindowSeconds));
        if (!rl.isAllowed()) {
            return ResponseEntity.status(429)
                    .header(HEADER_RETRY_AFTER, String.valueOf(rl.getRetryAfterSeconds()))
                    .body(Map.of("ok", false, KEY_REASON, REASON_RATE_LIMITED));
        }
        String email = body.getOrDefault(KEY_EMAIL, "");
        String refresh = body.getOrDefault("refreshToken", "");
        if (email.isBlank() || refresh.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("invalid payload");
        }
        return refreshTokens.rotate(refresh, email)
                .map(newRaw -> {
                    // New access token
                    String rolesCsv = accounts.findByEmail(email)
                            .map(com.mcmxciillan.axon.model.UserAccount::getRoles)
                            .orElse("USER");
                    java.util.List<String> roles = java.util.Arrays.stream(rolesCsv.split(","))
                            .map(String::trim).filter(s -> !s.isEmpty()).toList();
                    String jwtToken = jwt.create(Map.of("sub", email, KEY_ROLES, roles));
                    ResponseCookie jwtCookie = ResponseCookie.from(JWT_COOKIE, jwtToken)
                            .httpOnly(true)
                            .secure(cookieSecure)
                            .path("/")
                            .sameSite(cookieSameSite)
                            .build();
                    // Rotated refresh cookie
                    ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE, newRaw)
                            .httpOnly(true)
                            .secure(cookieSecure)
                            .path(AUTH_PATH)
                            .sameSite(cookieSameSite)
                            .build();
                    return ResponseEntity.ok()
                            .header(HEADER_SET_COOKIE, jwtCookie.toString())
                            .header(HEADER_SET_COOKIE, refreshCookie.toString())
                            .body((Object) Map.of("ok", true));
                })
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body((Object) Map.of("ok", false, KEY_REASON, "invalid refresh")));
    }

    @PostMapping("/verify")
    public ResponseEntity<Object> verify(@RequestBody VerifyReq req) {
        accounts.verify(req.getEmail());
        return ResponseEntity.ok(Map.of("verified", true));
    }

    @PostMapping("/verify/request")
    public ResponseEntity<Object> requestVerification(Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String vkey = "verifyreq:" + auth.getName().toLowerCase();
        var vrl = rateLimiter.consume(vkey, 1, verifyRequestCapacity,
                java.time.Duration.ofSeconds(verifyRequestWindowSeconds));
        if (!vrl.isAllowed()) {
            return ResponseEntity.status(429)
                    .header(HEADER_RETRY_AFTER, String.valueOf(vrl.getRetryAfterSeconds()))
                    .body(Map.of("ok", false, KEY_REASON, REASON_RATE_LIMITED));
        }
        String token = verification.issue(auth.getName(), java.time.Duration.ofHours(24));
        emailService.sendVerificationToken(auth.getName(), token);
        // Return token only when allowed (dev/test). In prod, omit it.
        if (returnTokensInResponse) {
            return ResponseEntity.ok(Map.of("ok", true, KEY_TOKEN, token));
        } else {
            return ResponseEntity.ok(Map.of("ok", true));
        }
    }

    @PostMapping("/verify/confirm")
    public ResponseEntity<Object> confirmVerification(@RequestBody Map<String, String> body) {
        String token = body.getOrDefault(KEY_TOKEN, "");
        if (token.isBlank())
            return ResponseEntity.badRequest().body("missing token");
        boolean ok = verification.confirm(token);
        if (!ok)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("invalid or expired token");
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/profile")
    public ResponseEntity<Object> profile(@RequestBody ProfileReq req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        UserAccount u = accounts.updateProfile(auth.getName(), req.getBio(), req.getStateOfLicensure(),
                req.getLicenseNumber());
        return ResponseEntity.ok(Map.of(
                KEY_EMAIL, u.getEmail(),
                "name", u.getName(),
                "bio", u.getBio(),
                "stateOfLicensure", u.getStateOfLicensure(),
                "licenseNumber", u.getLicenseNumber(),
                "verified", u.isVerified()));
    }

    @PostMapping("/roles/clinician/apply")
    public ResponseEntity<Object> applyClinician(@RequestBody ClinicianApplyReq req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            UserAccount u = accounts.applyClinicianRole(auth.getName(), req.getStateOfLicensure(),
                    req.getLicenseNumber());
            ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
            if (jwt.isEnabled()) {
                String token = jwt.create(Map.of("sub", u.getEmail(), KEY_ROLES, u.getRoles()));
                ResponseCookie cookie = ResponseCookie.from(JWT_COOKIE, token)
                        .httpOnly(true)
                        .secure(cookieSecure)
                        .path("/")
                        .sameSite(cookieSameSite)
                        .build();
                builder.header(HEADER_SET_COOKIE, cookie.toString());
            }
            return builder.body(Map.of(
                    KEY_ROLES, u.getRoles(),
                    "stateOfLicensure", u.getStateOfLicensure(),
                    "licenseNumber", u.getLicenseNumber()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    @Data
    public static class RegisterReq {
        private String name; // legacy support
        private String firstName;
        private String lastName;
        private String email;
        private String password;
    }

    @Data
    public static class LoginReq {
        private String email;
        private String password;
    }

    @Data
    public static class VerifyReq {
        private String email;
    }

    @Data
    public static class ProfileReq {
        private String bio;
        private String stateOfLicensure;
        private String licenseNumber;
    }

    @Data
    public static class ClinicianApplyReq {
        private String stateOfLicensure;
        private String licenseNumber;
    }

    @Data
    public static class ChangePasswordReq {
        private String currentPassword;
        private String newPassword;
    }

    @Data
    public static class ResetRequest {
        private String email;
    }

    @Data
    public static class ResetConfirmReq {
        private String token;
        private String newPassword;
    }

    @PostMapping("/change-password")
    public ResponseEntity<Object> changePassword(@RequestBody ChangePasswordReq req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String email = auth.getName();
        String current = req == null ? null : req.getCurrentPassword();
        String next = req == null ? null : req.getNewPassword();
        if (!isPasswordStrong(next)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(MSG_WEAK_PASSWORD);
        }
        // Reuse login rate limit window for anti-abuse of password change attempts
        String key = "pwdchg:" + email.toLowerCase();
        var rl = rateLimiter.consume(key, 1, loginCapacity, java.time.Duration.ofSeconds(loginWindowSeconds));
        if (!rl.isAllowed()) {
            return ResponseEntity.status(429)
                    .header(HEADER_RETRY_AFTER, String.valueOf(rl.getRetryAfterSeconds()))
                    .body(Map.of("ok", false, KEY_REASON, REASON_RATE_LIMITED));
        }
        try {
            boolean ok = accounts.changePassword(email, current, next);
            if (!ok)
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("change failed");
            // Revoke all refresh tokens so other sessions are signed out
            refreshTokens.revokeAllForUser(email);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException _) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("invalid current password");
        }
    }

    @PostMapping("/reset/request")
    public ResponseEntity<Object> resetRequest(@RequestBody ResetRequest req) {
        if (req == null || req.getEmail() == null || req.getEmail().isBlank())
            return ResponseEntity.badRequest().body("invalid email");
        // Basic rate limit per email to reduce abuse
        String key = "resetreq:" + req.getEmail().toLowerCase();
        var rl = rateLimiter.consume(key, 1, resetRequestCapacity,
                java.time.Duration.ofSeconds(resetRequestWindowSeconds));
        if (!rl.isAllowed()) {
            return ResponseEntity.status(429)
                    .header(HEADER_RETRY_AFTER, String.valueOf(rl.getRetryAfterSeconds()))
                    .body(Map.of("ok", false, KEY_REASON, REASON_RATE_LIMITED));
        }
        // Issue a token tied to the email; in production send via email
        String token = verification.issue(req.getEmail(), java.time.Duration.ofSeconds(resetTtlSeconds), "reset");
        emailService.sendResetToken(req.getEmail(), token);
        if (returnTokensInResponse) {
            return ResponseEntity.ok(Map.of("ok", true, KEY_TOKEN, token));
        } else {
            return ResponseEntity.ok(Map.of("ok", true));
        }
    }

    @PostMapping("/reset/confirm")
    public ResponseEntity<Object> resetConfirm(@RequestBody ResetConfirmReq req) {
        if (req == null || req.getToken() == null || req.getToken().isBlank())
            return ResponseEntity.badRequest().body("missing token");
        if (!isPasswordStrong(req.getNewPassword()))
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(MSG_WEAK_PASSWORD);
        var emailOpt = verification.consume(req.getToken(), "reset");
        if (emailOpt.isEmpty())
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("invalid or expired token");
        String email = emailOpt.get();
        accounts.setPasswordDirect(email, req.getNewPassword());
        // Revoke all refresh tokens for this user since password changed
        refreshTokens.revokeAllForUser(email);
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
