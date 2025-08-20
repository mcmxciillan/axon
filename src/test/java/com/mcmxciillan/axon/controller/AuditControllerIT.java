package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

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
class AuditControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void list_withFilters_and_export_ndjson() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");

        // Create a case
        CreateCaseRequest cReq = new CreateCaseRequest();
        cReq.setTitle("Audit IT Case");
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(cReq, json), Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Add a member and a note to generate distinct actions
        AddMemberRequest add = new AddMemberRequest();
        add.setUsername("user");
        add.setRole(CaseRole.MEMBER);
        ResponseEntity<String> addResp = clinician.exchange(url("/cases/" + caseId + "/members"), HttpMethod.POST,
                new HttpEntity<>(add, json), String.class);
        assertThat(addResp.getStatusCode().value()).isEqualTo(201);

        AddNoteRequest note = new AddNoteRequest();
        note.setContent("Hello from audit test");
        ResponseEntity<String> noteResp = clinician.exchange(url("/cases/" + caseId + "/notes"), HttpMethod.POST,
                new HttpEntity<>(note, json), String.class);
        assertThat(noteResp.getStatusCode().value()).isEqualTo(201);

        // Unfiltered list should include multiple audit events
        ResponseEntity<String> list = clinician.getForEntity(url("/cases/" + caseId + "/audit?page=0&size=20"),
                String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains("CASE_CREATE");
        assertThat(list.getBody()).contains("CASE_MEMBER_ADD");
        assertThat(list.getBody()).contains("CASE_NOTE_ADD");

        // Filter by action should only include the requested action
        ResponseEntity<String> byAction = clinician.getForEntity(
                url("/cases/" + caseId + "/audit?action=CASE_NOTE_ADD&page=0&size=10"), String.class);
        assertThat(byAction.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(byAction.getBody()).contains("CASE_NOTE_ADD");
        assertThat(byAction.getBody()).doesNotContain("CASE_MEMBER_ADD");
        assertThat(byAction.getBody()).doesNotContain("CASE_CREATE");

        // Filter by actor should include clinician
        ResponseEntity<String> byActor = clinician.getForEntity(
                url("/cases/" + caseId + "/audit?actor=clinician&page=0&size=10"), String.class);
        assertThat(byActor.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(byActor.getBody()).contains("\"actor\":\"clinician\"");

        // Time window filters: since in the future should yield an empty page
        String sinceFuture = Instant.now().plusSeconds(3600).toString();
        ResponseEntity<String> sinceEmpty = clinician.getForEntity(
                url("/cases/" + caseId + "/audit?since=" + sinceFuture + "&page=0&size=10"), String.class);
        assertThat(sinceEmpty.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(sinceEmpty.getBody()).contains("\"content\":[]");

        // NDJSON export should return content with correct headers and include known
        // actions
        ResponseEntity<String> export = clinician.getForEntity(url("/cases/" + caseId + "/audit/export"), String.class);
        System.out.println("Export status=" + export.getStatusCode() + ", ct=" + export.getHeaders().getContentType());
        assertThat(export.getStatusCode().is2xxSuccessful())
                .withFailMessage(() -> "Export failed: status=" + export.getStatusCode() + ", body=" + export.getBody())
                .isTrue();
        assertThat(export.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_NDJSON);
        assertThat(export.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .contains("case-" + caseId + "-audit.ndjson");
        assertThat(export.getBody()).contains("CASE_CREATE");
        assertThat(export.getBody()).contains("CASE_NOTE_ADD");
    }
}
