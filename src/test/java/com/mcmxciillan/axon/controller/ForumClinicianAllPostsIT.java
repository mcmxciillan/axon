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

import com.mcmxciillan.axon.model.ForumPost;
import com.mcmxciillan.axon.model.ForumThread;
import com.mcmxciillan.axon.service.ForumService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForumClinicianAllPostsIT {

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
    void clinician_can_view_all_posts_including_pending_after_report() {
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create thread (approved by default)
        var req = new ForumController.CreateThreadRequest("Moderation view", "Body", true, "");
        ForumThread t = user.postForEntity(url("/forum/threads"), new HttpEntity<>(req, json), ForumThread.class)
                .getBody();

        // Create a reply (approved by default)
        ForumPost p1 = user.postForEntity(url("/forum/threads/" + t.getId() + "/posts"),
                new HttpEntity<>(new ForumController.ReplyRequest("A pending reply", true), json), ForumPost.class)
                .getBody();
        assertThat(p1).isNotNull();

        // Report the reply -> becomes pending
        user.postForEntity(url("/forum/posts/" + p1.getId() + "/report"), null, Void.class);

        // Public endpoint should not show pending
        String publicList = rest.getForObject(url("/forum/threads/" + t.getId() + "/posts"), String.class);
        assertThat(publicList).doesNotContain("A pending reply");

        // Clinician endpoint should include it
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        String all = clinician.getForObject(url("/forum/threads/" + t.getId() + "/posts/all"), String.class);
        assertThat(all).contains("A pending reply");
    }
}
