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

import com.mcmxciillan.axon.controller.CaseController.CreateCaseRequest;
import com.mcmxciillan.axon.model.Case;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.cases.require-consent=true"
})
@ActiveProfiles("test")
class CaseConsentIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void consentRequired_blocksUntilGranted_thenAllows_thenBlocksAfterRevoke() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create a case
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("Consent Case");
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(req, headers),
                Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Access blocked before consent
        ResponseEntity<String> blocked = clinician.getForEntity(url("/cases/" + caseId), String.class);
        assertThat(blocked.getStatusCode().value()).isEqualTo(403);

        // Grant consent
        ResponseEntity<String> granted = clinician.postForEntity(url("/cases/" + caseId + "/consents"),
                new HttpEntity<>("{}", headers), String.class);
        assertThat(granted.getStatusCode().value()).isEqualTo(201);

        // Access allowed
        ResponseEntity<String> allowed = clinician.getForEntity(url("/cases/" + caseId), String.class);
        assertThat(allowed.getStatusCode().is2xxSuccessful()).isTrue();

        // Revoke consent
        ResponseEntity<String> revoked = clinician.postForEntity(url("/cases/" + caseId + "/consents/revoke"),
                new HttpEntity<>(null, headers), String.class);
        assertThat(revoked.getStatusCode().is2xxSuccessful()).isTrue();

        // Access blocked again
        ResponseEntity<String> blockedAgain = clinician.getForEntity(url("/cases/" + caseId), String.class);
        assertThat(blockedAgain.getStatusCode().value()).isEqualTo(403);
    }
}
