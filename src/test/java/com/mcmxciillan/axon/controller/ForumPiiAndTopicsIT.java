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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForumPiiAndTopicsIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void anonymous_posts_strip_pii_and_topics_are_captured() {
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        var tReq = new ForumController.CreateThreadRequest(
                "PII Test",
                "Email me at person@example.com or call 919-555-1212. Visit https://example.com",
                true,
                "burnout, billing issue, CBT");
        ResponseEntity<ForumThread> tResp = user.postForEntity(url("/forum/threads"), new HttpEntity<>(tReq, json),
                ForumThread.class);
        assertThat(tResp.getStatusCode().value()).isEqualTo(201);
        ForumThread t = tResp.getBody();
        assertThat(t).isNotNull();
        assertThat(t.getContent()).doesNotContain("person@example.com");
        assertThat(t.getContent()).doesNotContain("919-555-1212");
        assertThat(t.getContent()).doesNotContain("https://example.com");
        assertThat(t.getContent()).contains("[redacted-email]");
        assertThat(t.getContent()).contains("[redacted-phone]");
        assertThat(t.getContent()).contains("[redacted-url]");

        var clinician = rest.withBasicAuth("clinician", "test-clin");
        ResponseEntity<Void> ap = clinician.postForEntity(url("/forum/threads/" + t.getId() + "/approve"), null,
                Void.class);
        assertThat(ap.getStatusCode().is2xxSuccessful()).isTrue();

        String dto = rest.getForObject(url("/forum/threads/" + t.getId()), String.class);
        assertThat(dto).contains("topics")
                .contains("burnout")
                .contains("billing issue")
                .contains("CBT");

        var pReq = new ForumController.ReplyRequest("My SSN is 123-45-6789", true);
        ResponseEntity<ForumPost> pResp = user.postForEntity(url("/forum/threads/" + t.getId() + "/posts"),
                new HttpEntity<>(pReq, json), ForumPost.class);
        assertThat(pResp.getStatusCode().value()).isEqualTo(201);
        ForumPost p = pResp.getBody();
        assertThat(p).isNotNull();
        assertThat(p.getContent()).doesNotContain("123-45-6789");
        assertThat(p.getContent()).contains("[redacted-ssn]");
    }
}
