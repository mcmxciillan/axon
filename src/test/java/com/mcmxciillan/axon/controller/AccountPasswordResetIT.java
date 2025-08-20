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
        "app.jwt.ttl-seconds=120"
})
class AccountPasswordResetIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void password_reset_request_and_confirm_flow() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "reset@test.example";
        String pass = "password-1";
        // register
        ResponseEntity<Map<String, Object>> reg = rest.exchange(url("/auth/register"), HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", "R", "lastName", "User", "email", email, "password", pass), json),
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

        // confirm reset with weak password -> 400
        ResponseEntity<String> weak = rest.postForEntity(url("/auth/reset/confirm"),
                new HttpEntity<>(Map.of("token", token, "newPassword", "short"), json), String.class);
        assertThat(weak.getStatusCode().value()).isEqualTo(400);

        // confirm reset success
        ResponseEntity<Map<String, Object>> conf = rest.exchange(url("/auth/reset/confirm"), HttpMethod.POST,
                new HttpEntity<>(Map.of("token", token, "newPassword", "password-2"), json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(conf.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(Boolean.parseBoolean(String.valueOf(conf.getBody().get("ok")))).isTrue();

        // can login with new password
        ResponseEntity<String> login2 = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", "password-2"), json), String.class);
        assertThat(login2.getStatusCode().is2xxSuccessful()).isTrue();

        // token is one-time: confirm again should fail
        ResponseEntity<String> again = rest.postForEntity(url("/auth/reset/confirm"),
                new HttpEntity<>(Map.of("token", token, "newPassword", "password-3"), json), String.class);
        assertThat(again.getStatusCode().is4xxClientError()).isTrue();
    }
}
