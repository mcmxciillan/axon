package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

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

import com.mcmxciillan.axon.controller.AttachmentController.UploadReq;
import com.mcmxciillan.axon.controller.CaseController.CreateCaseRequest;
import com.mcmxciillan.axon.model.Case;
import com.mcmxciillan.axon.service.RateLimiterService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.cases.require-consent=true",
        "app.attachments.uploads-per-minute=1",
        "app.attachments.downloads-per-minute=1"
})
@ActiveProfiles("test")
class AttachmentRateLimitIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    RateLimiterService rateLimiter;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void upload_and_download_are_rate_limited_per_user() {
        rateLimiter.clearAll();
        TestRestTemplate clinician = rest.withBasicAuth("clinician2", "test-clin2");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create a case
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("RL Case");
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(req, headers),
                Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Grant consent so we can upload/download
        ResponseEntity<String> granted = clinician.postForEntity(url("/cases/" + caseId + "/consents"),
                new HttpEntity<>("{}", headers), String.class);
        assertThat(granted.getStatusCode().value()).isEqualTo(201);

        // First upload should pass
        UploadReq upload = new UploadReq();
        upload.setFilename("note.txt");
        upload.setContentType("text/plain");
        upload.setBytes("hello world".getBytes(StandardCharsets.UTF_8));
        ResponseEntity<String> up1 = clinician.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(up1.getStatusCode().value()).isEqualTo(201);
        // Headers should include rate limit info
        assertThat(up1.getHeaders().getFirst("X-RateLimit-Limit")).isNotBlank();
        assertThat(up1.getHeaders().getFirst("X-RateLimit-Remaining")).isNotBlank();

        // Second upload immediately should be rate limited
        ResponseEntity<String> up2 = clinician.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(up2.getStatusCode().value()).isEqualTo(429);
        assertThat(up2.getHeaders().getFirst("X-RateLimit-Limit")).isNotBlank();
        assertThat(up2.getHeaders().getFirst("Retry-After")).isNotBlank();

        // Extract attachment id from first upload response for download tests
        String body = up1.getBody();
        String marker = "\"id\":\"";
        int idIdx = body.indexOf(marker);
        int start = idIdx + marker.length();
        int end = body.indexOf('"', start);
        String attId = body.substring(start, end);

        // First download should pass
        ResponseEntity<byte[]> dl1 = clinician.getForEntity(url("/cases/" + caseId + "/attachments/" + attId),
                byte[].class);
        assertThat(dl1.getStatusCode().value()).isEqualTo(200);
        assertThat(dl1.getHeaders().getFirst("X-RateLimit-Limit")).isNotBlank();
        assertThat(dl1.getHeaders().getFirst("X-RateLimit-Remaining")).isNotBlank();

        // Second download immediately should be rate limited
        ResponseEntity<byte[]> dl2 = clinician.getForEntity(url("/cases/" + caseId + "/attachments/" + attId),
                byte[].class);
        assertThat(dl2.getStatusCode().value()).isEqualTo(429);
        assertThat(dl2.getHeaders().getFirst("Retry-After")).isNotBlank();
    }

    @Test
    void rate_limit_isolated_between_users() {
        rateLimiter.clearAll();
        TestRestTemplate owner = rest.withBasicAuth("clinician2", "test-clin2");
        TestRestTemplate member = rest.withBasicAuth("user", "test-user");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create case as owner
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("RL Isolation Case");
        ResponseEntity<Case> created = owner.postForEntity(url("/cases"), new HttpEntity<>(req, headers), Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Grant consent so both users can access
        ResponseEntity<String> granted = owner.postForEntity(url("/cases/" + caseId + "/consents"),
                new HttpEntity<>("{}", headers), String.class);
        assertThat(granted.getStatusCode().value()).isEqualTo(201);

        // Add 'user' as a MEMBER
        var addMemberBody = new com.mcmxciillan.axon.controller.CaseController.AddMemberRequest();
        addMemberBody.setUsername("user");
        addMemberBody.setRole(com.mcmxciillan.axon.model.CaseRole.MEMBER);
        ResponseEntity<String> added = owner.postForEntity(url("/cases/" + caseId + "/members"),
                new HttpEntity<>(addMemberBody, headers), String.class);
        assertThat(added.getStatusCode().value()).isEqualTo(201);

        // Prepare upload payload
        UploadReq upload = new UploadReq();
        upload.setFilename("note.txt");
        upload.setContentType("text/plain");
        upload.setBytes("hello world".getBytes(StandardCharsets.UTF_8));

        // Owner consumes upload limit
        ResponseEntity<String> up1 = owner.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(up1.getStatusCode().value()).isEqualTo(201);
        ResponseEntity<String> up2 = owner.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(up2.getStatusCode().value()).isEqualTo(429);

        // Member should still be able to upload (separate bucket)
        ResponseEntity<String> upMember = member.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(upMember.getStatusCode().value()).isEqualTo(201);

        // Extract attachment id from owner's first upload for downloads
        String body = up1.getBody();
        String marker = "\"id\":\"";
        int idIdx = body.indexOf(marker);
        int start = idIdx + marker.length();
        int end = body.indexOf('"', start);
        String attId = body.substring(start, end);

        // Owner consumes download limit
        ResponseEntity<byte[]> dl1 = owner.getForEntity(url("/cases/" + caseId + "/attachments/" + attId),
                byte[].class);
        assertThat(dl1.getStatusCode().value()).isEqualTo(200);
        ResponseEntity<byte[]> dl2 = owner.getForEntity(url("/cases/" + caseId + "/attachments/" + attId),
                byte[].class);
        assertThat(dl2.getStatusCode().value()).isEqualTo(429);

        // Member should still be able to download
        ResponseEntity<byte[]> dlMember = member.getForEntity(url("/cases/" + caseId + "/attachments/" + attId),
                byte[].class);
        assertThat(dlMember.getStatusCode().value()).isEqualTo(200);
    }
}
