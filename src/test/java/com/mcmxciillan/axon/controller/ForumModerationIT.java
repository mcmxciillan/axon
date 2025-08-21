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
import com.mcmxciillan.axon.service.ForumService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForumModerationIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    ForumService forumService;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void approving_makes_thread_visible_publicly() {
        TestRestTemplate user = rest.withBasicAuth("clinician", "test-clin");
        var req = new ForumController.CreateThreadRequest("Peer support question", "Contact 919-555-1234", true, "");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<ForumThread> created = user.postForEntity(url("/forum/threads"), new HttpEntity<>(req, headers),
                ForumThread.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        ForumThread t = created.getBody();
        assertThat(t).isNotNull();
        assertThat(t.getStatus()).isEqualTo(ForumThread.ModerationStatus.PENDING);

        // Approve via service (admin flow TBD)
        forumService.moderateThread(t.getId(), ForumThread.ModerationStatus.APPROVED);

        // Now publicly visible
        ResponseEntity<String> list = rest.getForEntity(url("/forum/threads"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains(t.getId());
    }
}
