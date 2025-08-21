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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import com.mcmxciillan.axon.model.ForumThread;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.dev.moderator.pass=test-mod"
})
class ForumModeratorRoleIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void moderator_can_approve() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        // Create as user
        var user = rest.withBasicAuth("user", "test-user");
        ForumThread t = user.postForEntity(url("/forum/threads"),
                new HttpEntity<>(
                        new com.mcmxciillan.axon.controller.ForumController.CreateThreadRequest("t", "b", true, ""),
                        json),
                ForumThread.class).getBody();
        assertThat(t).isNotNull();
        // Approve as moderator
        var mod = rest.withBasicAuth("moderator", "test-mod");
        var approve = mod.postForEntity(url("/forum/threads/" + t.getId() + "/approve"), new HttpEntity<>(null, json),
                Void.class);
        assertThat(approve.getStatusCode().value()).isEqualTo(204);
    }
}
