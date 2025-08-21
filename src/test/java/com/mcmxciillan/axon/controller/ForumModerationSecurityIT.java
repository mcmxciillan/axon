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
class ForumModerationSecurityIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void only_clinician_can_moderate() {
        var req = new ForumController.CreateThreadRequest("Title", "Body", true, "");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create as user
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        ForumThread t = user.postForEntity(url("/forum/threads"), new HttpEntity<>(req, json), ForumThread.class)
                .getBody();
        assertThat(t).isNotNull();

        // User cannot approve
        ResponseEntity<Void> userApprove = user.postForEntity(url("/forum/threads/" + t.getId() + "/approve"),
                new HttpEntity<>(null, json), Void.class);
        assertThat(userApprove.getStatusCode().value()).isEqualTo(403);

        // Clinician can approve
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        ResponseEntity<Void> clinApprove = clinician.postForEntity(url("/forum/threads/" + t.getId() + "/approve"),
                new HttpEntity<>(null, json), Void.class);
        assertThat(clinApprove.getStatusCode().value()).isEqualTo(204);
    }
}
