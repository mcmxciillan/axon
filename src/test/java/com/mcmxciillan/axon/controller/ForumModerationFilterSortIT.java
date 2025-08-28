package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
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
import org.springframework.test.annotation.DirtiesContext;

import com.mcmxciillan.axon.model.ForumThread;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class ForumModerationFilterSortIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    @SuppressWarnings("java:S2925") // allow small Thread.sleep for ordering in tests
    void moderation_threads_support_author_filter_and_sort_with_reported_items() throws Exception {
        var user = rest.withBasicAuth("user", "test-user");
        var clinician = rest.withBasicAuth("clinician", "test-clin");

        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create 3 threads (approved by default), 1 by user and 2 by clinician, spaced
        // to ensure ordering
        var tReq1 = new ForumController.CreateThreadRequest("A1", "Body A1", true, "");
        var tReq2 = new ForumController.CreateThreadRequest("B2", "Body B2", true, "");
        var tReq3 = new ForumController.CreateThreadRequest("C3", "Body C3", true, "");
        ResponseEntity<ForumThread> t1 = user.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq1, json),
                ForumThread.class);
        Thread.sleep(5);
        ResponseEntity<ForumThread> t2 = clinician.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq2, json),
                ForumThread.class);
        Thread.sleep(5);
        ResponseEntity<ForumThread> t3 = clinician.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq3, json),
                ForumThread.class);
        assertThat(t1.getStatusCode().value()).isEqualTo(201);
        assertThat(t2.getStatusCode().value()).isEqualTo(201);
        assertThat(t3.getStatusCode().value()).isEqualTo(201);

        // Report them into PENDING to appear in moderation queues
        user.postForEntity(url("/forum/threads/" + t1.getBody().getId() + "/report"), null, Void.class);
        clinician.postForEntity(url("/forum/threads/" + t2.getBody().getId() + "/report"), null, Void.class);
        clinician.postForEntity(url("/forum/threads/" + t3.getBody().getId() + "/report"), null, Void.class);

        // Author filter (by username) should only return the user's thread
        ResponseEntity<Map<String, Object>> mtUser = clinician.exchange(
                url("/forum/moderation/threads?page=0&size=100&author=user&sort=createdAt,asc"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mtUser.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> mtUserBody = mtUser.getBody();
        assertThat(mtUserBody).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contentUser = (List<Map<String, Object>>) mtUserBody.get("content");
        assertThat(contentUser).isNotEmpty();
        assertThat(contentUser.stream().map(m -> (String) m.get("title"))).contains("A1");

        // Sort ASC
        ResponseEntity<Map<String, Object>> mtAsc = clinician.exchange(
                url("/forum/moderation/threads?page=0&size=100&sort=createdAt,asc"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mtAsc.getStatusCode().is2xxSuccessful()).isTrue();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> asc = (List<Map<String, Object>>) mtAsc.getBody().get("content");
        List<String> ascTitles = new ArrayList<>();
        for (var row : asc)
            ascTitles.add((String) row.get("title"));
        assertThat(ascTitles).contains("A1", "B2", "C3");
        // Ensure ordering is non-descending by createdAt by checking positions of known
        // titles
        assertThat(ascTitles.indexOf("A1")).isLessThan(ascTitles.indexOf("B2"));
        assertThat(ascTitles.indexOf("B2")).isLessThan(ascTitles.indexOf("C3"));

        // Sort DESC
        ResponseEntity<Map<String, Object>> mtDesc = clinician.exchange(
                url("/forum/moderation/threads?page=0&size=100&sort=createdAt,desc"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mtDesc.getStatusCode().is2xxSuccessful()).isTrue();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> desc = (List<Map<String, Object>>) mtDesc.getBody().get("content");
        List<String> descTitles = new ArrayList<>();
        for (var row : desc)
            descTitles.add((String) row.get("title"));
        assertThat(descTitles).contains("A1", "B2", "C3");
        assertThat(descTitles.indexOf("C3")).isLessThan(descTitles.indexOf("B2"));
        assertThat(descTitles.indexOf("B2")).isLessThan(descTitles.indexOf("A1"));
    }

    @Test
    @SuppressWarnings("java:S2925") // allow small Thread.sleep for ordering in tests
    void moderation_posts_support_author_filter_and_sort_with_reported_items() throws Exception {
        var user = rest.withBasicAuth("user", "test-user");
        var clinician = rest.withBasicAuth("clinician", "test-clin");

        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create two threads to place replies under (approved by default)
        var tReq1 = new ForumController.CreateThreadRequest("T-one", "Body 1", true, "");
        var tReq2 = new ForumController.CreateThreadRequest("T-two", "Body 2", true, "");
        ResponseEntity<ForumThread> t1 = user.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq1, json),
                ForumThread.class);
        ResponseEntity<ForumThread> t2 = clinician.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq2, json),
                ForumThread.class);
        assertThat(t1.getStatusCode().value()).isEqualTo(201);
        assertThat(t2.getStatusCode().value()).isEqualTo(201);

        // Create replies: user -> P1, clinician -> P2, user -> P3 (sleep to ensure
        // ordering)
        var pReq1 = new ForumController.ReplyRequest("P1", true);
        var pReq2 = new ForumController.ReplyRequest("P2", true);
        var pReq3 = new ForumController.ReplyRequest("P3", true);
        ResponseEntity<Map<String, Object>> p1 = user.exchange(url("/forum/threads/" + t1.getBody().getId() + "/posts"),
                HttpMethod.POST, new HttpEntity<>(pReq1, json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        Thread.sleep(5);
        ResponseEntity<Map<String, Object>> p2 = clinician.exchange(
                url("/forum/threads/" + t2.getBody().getId() + "/posts"),
                HttpMethod.POST, new HttpEntity<>(pReq2, json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        Thread.sleep(5);
        ResponseEntity<Map<String, Object>> p3 = user.exchange(url("/forum/threads/" + t1.getBody().getId() + "/posts"),
                HttpMethod.POST, new HttpEntity<>(pReq3, json), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(p1.getStatusCode().value()).isEqualTo(201);
        assertThat(p2.getStatusCode().value()).isEqualTo(201);
        assertThat(p3.getStatusCode().value()).isEqualTo(201);

        // Report all posts to move into moderation queue
        String p1Id = (String) p1.getBody().get("id");
        String p2Id = (String) p2.getBody().get("id");
        String p3Id = (String) p3.getBody().get("id");
        user.postForEntity(url("/forum/posts/" + p1Id + "/report"), null, Void.class);
        clinician.postForEntity(url("/forum/posts/" + p2Id + "/report"), null, Void.class);
        user.postForEntity(url("/forum/posts/" + p3Id + "/report"), null, Void.class);

        // Author filter (user)
        ResponseEntity<Map<String, Object>> mpUser = clinician.exchange(
                url("/forum/moderation/posts?page=0&size=100&author=user&sort=createdAt,asc"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mpUser.getStatusCode().is2xxSuccessful()).isTrue();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> mpUserContent = (List<Map<String, Object>>) mpUser.getBody().get("content");
        List<String> mpUserContents = new java.util.ArrayList<>();
        for (var row : mpUserContent)
            mpUserContents.add((String) row.get("content"));
        assertThat(mpUserContents).contains("P1", "P3");
        assertThat(mpUserContents.indexOf("P1")).isLessThan(mpUserContents.indexOf("P3"));

        // Sort DESC for all
        ResponseEntity<Map<String, Object>> mpDesc = clinician.exchange(
                url("/forum/moderation/posts?page=0&size=100&sort=createdAt,desc"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(mpDesc.getStatusCode().is2xxSuccessful()).isTrue();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> allDesc = (List<Map<String, Object>>) mpDesc.getBody().get("content");
        List<String> descContents = new ArrayList<>();
        for (var r : allDesc)
            descContents.add((String) r.get("content"));
        assertThat(descContents).contains("P1", "P2", "P3");
        assertThat(descContents.indexOf("P3")).isLessThan(descContents.indexOf("P2"));
        assertThat(descContents.indexOf("P2")).isLessThan(descContents.indexOf("P1"));
    }
}
