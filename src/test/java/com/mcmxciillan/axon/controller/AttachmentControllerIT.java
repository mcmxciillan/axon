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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.mcmxciillan.axon.controller.AttachmentController.UploadReq;
import com.mcmxciillan.axon.controller.CaseController.CreateCaseRequest;
import com.mcmxciillan.axon.model.Case;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.cases.require-consent=true"
})
@ActiveProfiles("test")
class AttachmentControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void uploadListDownload_roundTrip() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create a case
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("Attach Case");
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(req, headers),
                Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Grant consent so we can upload
        ResponseEntity<String> granted = clinician.postForEntity(url("/cases/" + caseId + "/consents"),
                new HttpEntity<>("{}", headers), String.class);
        assertThat(granted.getStatusCode().value()).isEqualTo(201);

        // Upload
        UploadReq upload = new UploadReq();
        upload.setFilename("hello.txt");
        upload.setContentType("text/plain");
        upload.setBytes("hello world".getBytes(StandardCharsets.UTF_8));
        ResponseEntity<String> up = clinician.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(up.getStatusCode().value()).isEqualTo(201);
        assertThat(up.getBody()).contains("hello.txt");

        // List
        ResponseEntity<String> list = clinician.getForEntity(url("/cases/" + caseId + "/attachments"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains("hello.txt");

        // Parse an attId (simple extraction from returned JSON)
        String body = up.getBody();
        String marker = "\"id\":\"";
        int idIdx = body.indexOf(marker);
        int start = idIdx + marker.length();
        int end = body.indexOf('"', start);
        String attId = body.substring(start, end);

        // Download
        ResponseEntity<byte[]> dl = clinician.exchange(url("/cases/" + caseId + "/attachments/" + attId),
                HttpMethod.GET, new HttpEntity<>(null, headers), byte[].class);
        assertThat(dl.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(new String(dl.getBody(), StandardCharsets.UTF_8)).isEqualTo("hello world");
    }
}
