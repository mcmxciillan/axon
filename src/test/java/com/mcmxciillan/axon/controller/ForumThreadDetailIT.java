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

import com.mcmxciillan.axon.model.ForumPost;
import com.mcmxciillan.axon.model.ForumThread;
import com.mcmxciillan.axon.service.ForumService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForumThreadDetailIT {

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
    void thread_detail_only_visible_when_approved_and_posts_paginated() {
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create thread (pending)
        var req = new ForumController.CreateThreadRequest("Title detail", "Body", true, "");
        ForumThread t = user.postForEntity(url("/forum/threads"), new HttpEntity<>(req, json), ForumThread.class)
                .getBody();
        assertThat(t).isNotNull();

        // Detail should be 404 until approved
        ResponseEntity<ForumThread> notFound = rest.getForEntity(url("/forum/threads/" + t.getId()), ForumThread.class);
        assertThat(notFound.getStatusCode().value()).isEqualTo(404);

        // Approve thread
        forumService.moderateThread(t.getId(), ForumThread.ModerationStatus.APPROVED);

        // Now visible
        ResponseEntity<ForumThread> ok = rest.getForEntity(url("/forum/threads/" + t.getId()), ForumThread.class);
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(ok.getBody()).isNotNull();

        // Add two replies (pending)
        ForumPost p1 = user
                .postForEntity(url("/forum/threads/" + t.getId() + "/posts"),
                        new HttpEntity<>(new ForumController.ReplyRequest("Reply one", true), json), ForumPost.class)
                .getBody();
        ForumPost p2 = user
                .postForEntity(url("/forum/threads/" + t.getId() + "/posts"),
                        new HttpEntity<>(new ForumController.ReplyRequest("Reply two", true), json), ForumPost.class)
                .getBody();
        assertThat(p1).isNotNull();
        assertThat(p2).isNotNull();

        // Approve only one reply; list should show only approved
        forumService.moderatePost(p1.getId(), ForumPost.ModerationStatus.APPROVED);

        ResponseEntity<String> postsPage = rest
                .getForEntity(url("/forum/threads/" + t.getId() + "/posts?size=1&page=0"), String.class);
        assertThat(postsPage.getBody()).contains("Reply one");
        assertThat(postsPage.getBody()).doesNotContain("Reply two");
    }
}
