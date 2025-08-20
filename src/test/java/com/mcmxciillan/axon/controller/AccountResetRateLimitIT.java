package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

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
        "app.auth.ratelimit.reset.capacity=1",
        "app.auth.ratelimit.reset.window-seconds=300"
})
class AccountResetRateLimitIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void reset_request_is_rate_limited() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "rl@test.example";
        // First request succeeds
        ResponseEntity<Map<String, Object>> ok = rest.exchange(url("/auth/reset/request"), HttpMethod.POST,
                new HttpEntity<>(Map.of("email", email), json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();

        // Second should be 429 with Retry-After
        ResponseEntity<String> second = rest.postForEntity(url("/auth/reset/request"),
                new HttpEntity<>(Map.of("email", email), json), String.class);
        assertThat(second.getStatusCode().value()).isEqualTo(429);
        assertThat(second.getHeaders().getFirst("Retry-After")).isNotBlank();
    }
}
