package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.mcmxciillan.axon.model.ForumThread;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForumModerationPagingIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void moderation_threads_and_posts_support_pagination_with_reported_items() {
        // Create pending threads and posts as a clinician user
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create 2 threads (approved by default)
        var tReq1 = new ForumController.CreateThreadRequest("T1", "Body one", true, "");
        var tReq2 = new ForumController.CreateThreadRequest("T2", "Body two", true, "");
        ResponseEntity<ForumThread> t1 = clinician.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq1, json),
                ForumThread.class);
        ResponseEntity<ForumThread> t2 = clinician.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq2, json),
                ForumThread.class);
        assertThat(t1.getStatusCode().value()).isEqualTo(201);
        assertThat(t2.getStatusCode().value()).isEqualTo(201);

        // Create 2 posts across the threads (approved by default)
        var pReq1 = new ForumController.ReplyRequest("Reply one", true);
        var pReq2 = new ForumController.ReplyRequest("Reply two", true);
        ResponseEntity<Map<String, Object>> p1 = clinician.exchange(
                url("/forum/threads/" + t1.getBody().getId() + "/posts"), HttpMethod.POST,
                new HttpEntity<>(pReq1, json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        ResponseEntity<Map<String, Object>> p2 = clinician.exchange(
                url("/forum/threads/" + t2.getBody().getId() + "/posts"), HttpMethod.POST,
                new HttpEntity<>(pReq2, json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(p1.getStatusCode().value()).isEqualTo(201);
        assertThat(p2.getStatusCode().value()).isEqualTo(201);

        // Report both threads and posts to move them to PENDING (for moderation queues)
        clinician.postForEntity(url("/forum/threads/" + t1.getBody().getId() + "/report"), null, Void.class);
        clinician.postForEntity(url("/forum/threads/" + t2.getBody().getId() + "/report"), null, Void.class);
        String p1Id = (String) p1.getBody().get("id");
        String p2Id = (String) p2.getBody().get("id");
        clinician.postForEntity(url("/forum/posts/" + p1Id + "/report"), null, Void.class);
        clinician.postForEntity(url("/forum/posts/" + p2Id + "/report"), null, Void.class);

        // Fetch moderation threads paged (size=1) using clinician role
        ResponseEntity<Map<String, Object>> mt0 = clinician.exchange(
                url("/forum/moderation/threads?page=0&size=1"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mt0.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> mt0Body = mt0.getBody();
        assertThat(mt0Body).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> mt0Content = (List<Map<String, Object>>) mt0Body.get("content");
        assertThat(mt0Content).isNotNull().hasSize(1);
        Number mtTotal = (Number) mt0Body.get("totalElements");
        assertThat(mtTotal.longValue()).isGreaterThanOrEqualTo(2L);

        ResponseEntity<Map<String, Object>> mt1 = clinician.exchange(
                url("/forum/moderation/threads?page=1&size=1"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mt1.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> mt1Body = mt1.getBody();
        assertThat(mt1Body).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> mt1Content = (List<Map<String, Object>>) mt1Body.get("content");
        assertThat(mt1Content).isNotNull().hasSize(1);

        // Fetch moderation posts paged (size=1)
        ResponseEntity<Map<String, Object>> mp0 = clinician.exchange(
                url("/forum/moderation/posts?page=0&size=1"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mp0.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> mp0Body = mp0.getBody();
        assertThat(mp0Body).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> mp0Content = (List<Map<String, Object>>) mp0Body.get("content");
        assertThat(mp0Content).isNotNull().hasSize(1);
        Number mpTotal = (Number) mp0Body.get("totalElements");
        assertThat(mpTotal.longValue()).isGreaterThanOrEqualTo(2L);

        ResponseEntity<Map<String, Object>> mp1 = clinician.exchange(
                url("/forum/moderation/posts?page=1&size=1"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mp1.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> mp1Body = mp1.getBody();
        assertThat(mp1Body).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> mp1Content = (List<Map<String, Object>>) mp1Body.get("content");
        assertThat(mp1Content).isNotNull().hasSize(1);
    }
}
