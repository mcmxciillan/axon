package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.mcmxciillan.axon.model.ForumThread;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForumControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void create_anonymous_thread_strips_pii_and_is_pending_until_approved() {
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        var req = new ForumController.CreateThreadRequest("Help with insurance claim",
                "Email me at john.doe@example.com or call 919-555-1234", true, "");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<ForumThread> created = user.postForEntity(url("/forum/threads"), new HttpEntity<>(req, headers),
                ForumThread.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        ForumThread t = created.getBody();
        assertThat(t).isNotNull();
        assertThat(t.getContent()).doesNotContain("john.doe@example.com");
        assertThat(t.getContent()).doesNotContain("919-555-1234");
        assertThat(t.getStatus()).isEqualTo(ForumThread.ModerationStatus.PENDING);

        // Public listing should not include it yet
        ResponseEntity<String> list = rest.getForEntity(url("/forum/threads"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).doesNotContain(t.getId());
    }
}
