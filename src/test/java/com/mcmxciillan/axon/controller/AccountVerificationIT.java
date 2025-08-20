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
class AccountVerificationIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void verification_request_and_confirm_flow() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "verify@test.example";
        String pass = "password-1";
        // register
        ResponseEntity<Map<String, Object>> reg = rest.exchange(url("/auth/register"), HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", "V", "lastName", "User", "email", email, "password", pass), json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(reg.getStatusCode().is2xxSuccessful()).isTrue();

        // login to get JWT for request endpoint (requires auth)
        ResponseEntity<String> login = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", pass), json), String.class);
        assertThat(login.getStatusCode().is2xxSuccessful()).isTrue();
        String cookies = String.join("; ", login.getHeaders().get(HttpHeaders.SET_COOKIE));
        HttpHeaders auth = new HttpHeaders();
        auth.setContentType(MediaType.APPLICATION_JSON);
        auth.set(HttpHeaders.COOKIE, cookies);

        // request verification token
        ResponseEntity<Map<String, Object>> req = rest.exchange(url("/auth/verify/request"), HttpMethod.POST,
                new HttpEntity<>(Map.of(), auth), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(req.getStatusCode().is2xxSuccessful()).isTrue();
        String token = String.valueOf(req.getBody().get("token"));
        assertThat(token).isNotBlank();

        // confirm
        ResponseEntity<Map<String, Object>> conf = rest.exchange(url("/auth/verify/confirm"), HttpMethod.POST,
                new HttpEntity<>(Map.of("token", token), json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(conf.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(Boolean.parseBoolean(String.valueOf(conf.getBody().get("ok")))).isTrue();

        // invalid confirm
        ResponseEntity<String> bad = rest.postForEntity(url("/auth/verify/confirm"),
                new HttpEntity<>(Map.of("token", "invalid"), json), String.class);
        assertThat(bad.getStatusCode().is4xxClientError()).isTrue();
    }
}
