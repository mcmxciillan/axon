package com.mcmxciillan.axon.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        // Tiny threshold/window/duration to keep test fast
        "app.auth.lockout.threshold=2",
        "app.auth.lockout.window-seconds=60",
        "app.auth.lockout.duration-seconds=1"
})
class AccountLockoutIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void locks_after_threshold_and_clears_on_success() {
        String email = "lock@test.example";
        String good = "good-pass";
        String bad = "bad-pass";
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Register
        ResponseEntity<Map<String, Object>> reg = rest.exchange(
                url("/auth/register"),
                HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", "Lock", "lastName", "Out", "email", email, "password", good),
                        json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(reg.getStatusCode().is2xxSuccessful()).isTrue();

        // 1st bad attempt -> 401
        ResponseEntity<String> bad1 = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", bad), json), String.class);
        assertThat(bad1.getStatusCode().value()).isEqualTo(401);

        // 2nd bad attempt -> reaches threshold -> 423 with Retry-After
        ResponseEntity<String> bad2 = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", bad), json), String.class);
        assertThat(bad2.getStatusCode().value()).isEqualTo(423);
        assertThat(bad2.getHeaders().getFirst("Retry-After")).isNotBlank();

        // While locked, even correct password returns 423
        ResponseEntity<String> locked = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", good), json), String.class);
        assertThat(locked.getStatusCode().value()).isEqualTo(423);

        // Busy-wait ~1.2s for lock to expire (avoid extra HTTP calls to preserve rate
        // limits)
        long start = System.currentTimeMillis();
        long spin = 0;
        while (System.currentTimeMillis() - start < 1200) {
            spin++;
        }
        assertThat(spin).isGreaterThan(0);

        // Now correct password should succeed and clear counters
        ResponseEntity<Map<String, Object>> ok = rest.exchange(
                url("/auth/login"),
                HttpMethod.POST,
                new HttpEntity<>(Map.of("email", email, "password", good), json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();

        // A subsequent bad attempt should not be immediately locked (fresh window)
        ResponseEntity<String> badAfter = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", bad), json), String.class);
        assertThat(badAfter.getStatusCode().value()).isEqualTo(401);
    }
}
