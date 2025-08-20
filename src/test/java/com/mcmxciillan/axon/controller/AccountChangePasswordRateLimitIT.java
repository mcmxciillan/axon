package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.jwt.enabled=true",
        "app.jwt.secret=test-secret",
        "app.jwt.ttl-seconds=120",
        // Use login rate limit capacity for password changes; set to 1 to trigger 429
        // on the second attempt quickly
        "app.auth.ratelimit.login.capacity=1",
        "app.auth.ratelimit.login.window-seconds=60"
})
class AccountChangePasswordRateLimitIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void change_password_rate_limits_with_retry_after_header() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "rate@test.example";
        String pass = "password-1";

        // Register
        ResponseEntity<Map<String, Object>> reg = rest.exchange(url("/auth/register"), HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", "RL", "lastName", "User", "email", email, "password", pass), json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(reg.getStatusCode().is2xxSuccessful()).isTrue();

        // Login and capture JWT cookie
        ResponseEntity<String> login = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", pass), json), String.class);
        assertThat(login.getStatusCode().is2xxSuccessful()).isTrue();
        List<String> setCookies = login.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).isNotNull();
        String jwtCookie = setCookies.stream().filter(s -> s.startsWith("AXON_JWT=")).findFirst().orElse("");
        assertThat(jwtCookie).isNotBlank();
        String jwt = cookieValue(jwtCookie);

        HttpHeaders auth = new HttpHeaders();
        auth.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);
        auth.setContentType(MediaType.APPLICATION_JSON);

        // First attempt (bad current) consumes the only capacity
        ResponseEntity<String> first = rest.postForEntity(url("/auth/change-password"),
                new HttpEntity<>(Map.of("currentPassword", "wrong", "newPassword", "password-2"), auth), String.class);
        // Could be 401 or 400 depending on policy, but should not be 429 yet
        assertThat(first.getStatusCode().value()).isIn(400, 401);

        // Second attempt should be rate limited
        ResponseEntity<String> second = rest.postForEntity(url("/auth/change-password"),
                new HttpEntity<>(Map.of("currentPassword", "wrong", "newPassword", "password-3"), auth), String.class);
        assertThat(second.getStatusCode().value()).isEqualTo(429);
        String ra = second.getHeaders().getFirst("Retry-After");
        assertThat(ra).isNotNull();
        assertThat(ra).matches("\\d+");
    }

    private static String cookieValue(String setCookie) {
        int start = setCookie.indexOf('=');
        int end = setCookie.indexOf(';');
        if (start < 0)
            return "";
        if (end < 0)
            end = setCookie.length();
        return setCookie.substring(start + 1, end);
    }
}
