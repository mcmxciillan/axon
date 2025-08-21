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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import com.mcmxciillan.axon.controller.ForumController;
import com.mcmxciillan.axon.model.ForumThread;
import com.mcmxciillan.axon.service.JwtService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.jwt.enabled=true",
        "app.jwt.secret=test-secret",
        "app.jwt.ttl-seconds=300"
})
class JwtAuthIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;
    @Autowired
    JwtService jwtService;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void can_authenticate_with_bearer_token_when_jwt_enabled() {
        String token = jwtService.create(Map.of("sub", "alice", "roles", "USER"));
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token);
        var req = new ForumController.CreateThreadRequest("JWT posting", "Hello from JWT", true, "");
        var created = rest.postForEntity(url("/forum/threads"), new HttpEntity<>(req, h), ForumThread.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getBody()).isNotNull();
        assertThat(created.getBody().getAuthorUsername()).isEqualTo("alice");
    }
}
