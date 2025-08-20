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
class CaseDisplayNameIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void members_include_displayName_and_notes_include_authorDisplayName() {
        var clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create case
        CreateCaseRequest cReq = new CreateCaseRequest();
        cReq.setTitle("DisplayName Case");
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(cReq, json), Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Add a member
        AddMemberRequest add = new AddMemberRequest();
        add.setUsername("user");
        add.setRole(CaseRole.MEMBER);
        ResponseEntity<String> addResp = clinician.exchange(url("/cases/" + caseId + "/members"), HttpMethod.POST,
                new HttpEntity<>(add, json), String.class);
        assertThat(addResp.getStatusCode().value()).isEqualTo(201);

        // List members and assert displayName field exists
        ResponseEntity<String> members = clinician.getForEntity(url("/cases/" + caseId + "/members"), String.class);
        assertThat(members.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(members.getBody()).contains("displayName");

        // Add a note and list notes; verify authorDisplayName present
        AddNoteRequest nReq = new AddNoteRequest();
        nReq.setContent("Hello");
        ResponseEntity<String> noteResp = clinician.exchange(url("/cases/" + caseId + "/notes"), HttpMethod.POST,
                new HttpEntity<>(nReq, json), String.class);
        assertThat(noteResp.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<String> notes = clinician.getForEntity(url("/cases/" + caseId + "/notes"), String.class);
        assertThat(notes.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(notes.getBody()).contains("authorDisplayName");
    }
}
