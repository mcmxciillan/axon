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
import com.mcmxciillan.axon.model.ForumPost;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForumDisplayNameIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void authorDisplayName_present_for_nonAnonymous_and_anonymous_shows_Anonymous() {
        var user = rest.withBasicAuth("user", "test-user");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create two threads: one non-anon, one anon
        var tPublicReq = new ForumController.CreateThreadRequest("Public Post", "content", false, "");
        ResponseEntity<ForumThread> tPublicResp = user.postForEntity(url("/forum/threads"),
                new HttpEntity<>(tPublicReq, json), ForumThread.class);
        assertThat(tPublicResp.getStatusCode().value()).isEqualTo(201);
        String tPublicId = tPublicResp.getBody().getId();

        var tAnonReq = new ForumController.CreateThreadRequest("Anon Post", "content", true, "");
        ResponseEntity<ForumThread> tAnonResp = user.postForEntity(url("/forum/threads"),
                new HttpEntity<>(tAnonReq, json), ForumThread.class);
        assertThat(tAnonResp.getStatusCode().value()).isEqualTo(201);
        String tAnonId = tAnonResp.getBody().getId();

        // Approve both as clinician (so they are visible via GET endpoints that return
        // DTOs)
        var clinician = rest.withBasicAuth("clinician", "test-clin");
        ResponseEntity<Void> ap1 = clinician.postForEntity(url("/forum/threads/" + tPublicId + "/approve"), null,
                Void.class);
        ResponseEntity<Void> ap2 = clinician.postForEntity(url("/forum/threads/" + tAnonId + "/approve"), null,
                Void.class);
        assertThat(ap1.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(ap2.getStatusCode().is2xxSuccessful()).isTrue();

        // Fetch each thread via DTO endpoint and assert authorDisplayName behavior
        ResponseEntity<String> dtoPublic = rest.getForEntity(url("/forum/threads/" + tPublicId), String.class);
        assertThat(dtoPublic.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(dtoPublic.getBody()).contains("authorDisplayName");
        assertThat(dtoPublic.getBody()).contains("\"authorDisplayName\":\"user\"");

        ResponseEntity<String> dtoAnon = rest.getForEntity(url("/forum/threads/" + tAnonId), String.class);
        assertThat(dtoAnon.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(dtoAnon.getBody()).contains("authorDisplayName");
        assertThat(dtoAnon.getBody()).contains("\"authorDisplayName\":\"Anonymous\"");

        // Add a reply to public thread (non-anon) and verify posts DTO contains display
        // name
        var replyReq = new ForumController.ReplyRequest("hello", false);
        ResponseEntity<ForumPost> reply = user.postForEntity(url("/forum/threads/" + tPublicId + "/posts"),
                new HttpEntity<>(replyReq, json), ForumPost.class);
        assertThat(reply.getStatusCode().value()).isEqualTo(201);

        // Approve the reply
        ResponseEntity<Void> apPost = clinician
                .postForEntity(url("/forum/posts/" + reply.getBody().getId() + "/approve"), null, Void.class);
        assertThat(apPost.getStatusCode().is2xxSuccessful()).isTrue();

        // Fetch posts DTO and verify authorDisplayName present
        ResponseEntity<String> posts = rest.getForEntity(url("/forum/threads/" + tPublicId + "/posts"), String.class);
        assertThat(posts.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(posts.getBody()).contains("authorDisplayName");
        assertThat(posts.getBody()).contains("\"authorDisplayName\":\"user\"");
    }
}
