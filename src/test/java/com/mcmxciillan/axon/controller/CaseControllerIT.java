package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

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

import com.mcmxciillan.axon.controller.CaseController.AddMemberRequest;
import com.mcmxciillan.axon.controller.CaseController.AddNoteRequest;
import com.mcmxciillan.axon.controller.CaseController.CreateCaseRequest;
import com.mcmxciillan.axon.model.Case;
import com.mcmxciillan.axon.model.CaseRole;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CaseControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void createAddMemberAddNote_happyPath() {
        // Authenticate as clinician
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");

        // Create case
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("Test Case");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(req, headers),
                Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getBody()).isNotNull();
        String caseId = created.getBody().getId();

        // Add another member
        AddMemberRequest add = new AddMemberRequest();
        add.setUsername("user"); // basic dev user
        add.setRole(CaseRole.MEMBER);
        ResponseEntity<String> addResp = clinician.exchange(url("/cases/" + caseId + "/members"), HttpMethod.POST,
                new HttpEntity<>(add, headers), String.class);
        assertThat(addResp.getStatusCode().value()).isEqualTo(201);

        // Add a note as owner
        AddNoteRequest note = new AddNoteRequest();
        note.setContent("Initial note");
        ResponseEntity<String> noteResp = clinician.exchange(url("/cases/" + caseId + "/notes"), HttpMethod.POST,
                new HttpEntity<>(note, headers), String.class);
        assertThat(noteResp.getStatusCode().value()).isEqualTo(201);

        // List notes as owner
        ResponseEntity<String> list = clinician.getForEntity(url("/cases/" + caseId + "/notes"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains("Initial note");
    }
}
