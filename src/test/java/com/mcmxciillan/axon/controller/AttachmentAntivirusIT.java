package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.mcmxciillan.axon.controller.AttachmentController.UploadReq;
import com.mcmxciillan.axon.controller.CaseController.CreateCaseRequest;
import com.mcmxciillan.axon.model.Case;
import com.mcmxciillan.axon.service.AntivirusScanner;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.cases.require-consent=true"
})
@ActiveProfiles("test")
class AttachmentAntivirusIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void antivirus_blocks_malware() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create case and grant consent
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("AV Case");
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(req, headers),
                Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();
        ResponseEntity<String> granted = clinician.postForEntity(url("/cases/" + caseId + "/consents"),
                new HttpEntity<>("{}", headers), String.class);
        assertThat(granted.getStatusCode().value()).isEqualTo(201);

        // Upload malicious content (simulated EICAR string)
        UploadReq upload = new UploadReq();
        upload.setFilename("eicar.txt");
        upload.setContentType("text/plain");
        upload.setBytes("X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*"
                .getBytes(StandardCharsets.US_ASCII));
        ResponseEntity<String> resp = clinician.postForEntity(url("/cases/" + caseId + "/attachments"),
                new HttpEntity<>(upload, headers), String.class);
        assertThat(resp.getStatusCode().value()).isEqualTo(400);
        assertThat(resp.getBody()).containsIgnoringCase("malware");
    }

    @TestConfiguration
    static class AvTestConfig {
        @Bean
        @Primary
        AntivirusScanner testAv() {
            return (bytes, filename, contentType) -> {
                String s = new String(bytes, StandardCharsets.US_ASCII);
                // Reference filename and contentType to satisfy analyzers
                boolean hint = filename != null && contentType != null && contentType.startsWith("text/");
                if (s.contains("EICAR-STANDARD-ANTIVIRUS-TEST-FILE") && hint) {
                    throw new RuntimeException("Malware detected");
                }
            };
        }
    }
}
