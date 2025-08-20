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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.cases.require-consent=true",
        "app.attachments.sniff-content-type=true",
        "app.attachments.reject-on-type-mismatch=true"
})
@ActiveProfiles("test")
class AttachmentContentTypeIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void upload_rejects_when_client_type_conflicts_with_sniffed() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create a case
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("CT Mismatch Case");
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(req, headers),
                Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Grant consent so we can upload
        ResponseEntity<String> granted = clinician.postForEntity(url("/cases/" + caseId + "/consents"),
                new HttpEntity<>("{}", headers), String.class);
        assertThat(granted.getStatusCode().value()).isEqualTo(201);

        // Prepare bytes that sniff as text/plain but claim as application/pdf
        UploadReq upload = new UploadReq();
        upload.setFilename("note.txt");
        upload.setContentType("application/pdf");
        upload.setBytes("hello world".getBytes(StandardCharsets.UTF_8));

        ResponseEntity<String> resp = clinician.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(resp.getStatusCode().value()).isEqualTo(400);
        assertThat(resp.getBody()).contains("Content type mismatch");
    }
}
