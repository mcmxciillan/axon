package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.awaitility.Awaitility.await;
import java.time.Duration;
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
        // Very short lifespan to simulate expiry quickly
        "app.auth.reset.ttl-seconds=1"
})
class AccountResetTokenExpiryIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void reset_token_expires_and_becomes_invalid() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "expiry@test.example";
        String pass = "password-1";
        // register
        ResponseEntity<Map<String, Object>> reg = rest.exchange(url("/auth/register"), HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", "E", "lastName", "User", "email", email, "password", pass), json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(reg.getStatusCode().is2xxSuccessful()).isTrue();

        // request reset token (public)
        ResponseEntity<Map<String, Object>> req = rest.exchange(url("/auth/reset/request"), HttpMethod.POST,
                new HttpEntity<>(Map.of("email", email), json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(req.getStatusCode().is2xxSuccessful()).isTrue();
        String token = String.valueOf(req.getBody().get("token"));
        assertThat(token).isNotBlank();

        // wait for expiry and assert eventually invalid
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            ResponseEntity<String> expired = rest.postForEntity(url("/auth/reset/confirm"),
                    new HttpEntity<>(Map.of("token", token, "newPassword", "password-2"), json), String.class);
            assertThat(expired.getStatusCode().is4xxClientError()).isTrue();
        });
    }
}
