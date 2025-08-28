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
    void reporting_hides_thread_until_reapproved() {
        TestRestTemplate user = rest.withBasicAuth("clinician", "test-clin");
        var req = new ForumController.CreateThreadRequest("Peer support question", "Contact 919-555-1234", true, "");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<ForumThread> created = user.postForEntity(url("/forum/threads"), new HttpEntity<>(req, headers),
                ForumThread.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        ForumThread t = created.getBody();
        assertThat(t).isNotNull();
        assertThat(t.getStatus()).isEqualTo(ForumThread.ModerationStatus.APPROVED);

        // Publicly visible initially
        ResponseEntity<String> list = rest.getForEntity(url("/forum/threads"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains(t.getId());

        // Report the thread, which moves it to PENDING and hides from public
        user.postForEntity(url("/forum/threads/" + t.getId() + "/report"), null, Void.class);

        ResponseEntity<String> listAfterReport = rest.getForEntity(url("/forum/threads"), String.class);
        assertThat(listAfterReport.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(listAfterReport.getBody()).doesNotContain(t.getId());

        // Re-approve via service; visible again
        forumService.moderateThread(t.getId(), ForumThread.ModerationStatus.APPROVED);
        ResponseEntity<String> listAfterApprove = rest.getForEntity(url("/forum/threads"), String.class);
        assertThat(listAfterApprove.getBody()).contains(t.getId());
    }
}
