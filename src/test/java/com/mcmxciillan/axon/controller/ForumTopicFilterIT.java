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
class ForumTopicFilterIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void list_threads_can_filter_by_topic_case_insensitive() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        var user = rest.withBasicAuth("user", "test-user");
        var mod = rest.withBasicAuth("clinician", "test-clin");

        // Create two threads with different topics
        var t1Req = new ForumController.CreateThreadRequest("T1", "Body", true, "burnout, peer support");
        ForumThread t1 = user.postForEntity(url("/forum/threads"), new HttpEntity<>(t1Req, json), ForumThread.class)
                .getBody();
        var t2Req = new ForumController.CreateThreadRequest("T2", "Body", true, "billing issue, claims");
        ForumThread t2 = user.postForEntity(url("/forum/threads"), new HttpEntity<>(t2Req, json), ForumThread.class)
                .getBody();
        assertThat(t1).isNotNull();
        assertThat(t2).isNotNull();

        // Approve both
        mod.postForEntity(url("/forum/threads/" + t1.getId() + "/approve"), null, Void.class);
        mod.postForEntity(url("/forum/threads/" + t2.getId() + "/approve"), null, Void.class);

        // Filter by topic (case-insensitive, should only include T1 for burnout)
        ResponseEntity<String> burnout = rest.getForEntity(url("/forum/threads?topic=BURNOUT&size=10"), String.class);
        assertThat(burnout.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(burnout.getBody()).contains(t1.getId());
        assertThat(burnout.getBody()).doesNotContain(t2.getId());
    }
}
