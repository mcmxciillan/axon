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
import com.mcmxciillan.axon.controller.CaseController.CreateCaseRequest;
import com.mcmxciillan.axon.model.Case;
import com.mcmxciillan.axon.model.CaseRole;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CaseMembersIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void listAndRemoveMembers() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create case
        CreateCaseRequest req = new CreateCaseRequest();
        req.setTitle("Members Case");
        ResponseEntity<Case> created = clinician.postForEntity(url("/cases"), new HttpEntity<>(req, headers),
                Case.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String caseId = created.getBody().getId();

        // Add member
        AddMemberRequest add = new AddMemberRequest();
        add.setUsername("user");
        add.setRole(CaseRole.MEMBER);
        ResponseEntity<String> addResp = clinician.exchange(url("/cases/" + caseId + "/members"), HttpMethod.POST,
                new HttpEntity<>(add, headers), String.class);
        assertThat(addResp.getStatusCode().value()).isEqualTo(201);

        // List shows two members (owner + user)
        ResponseEntity<String> list = clinician.getForEntity(url("/cases/" + caseId + "/members"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains("clinician");
        assertThat(list.getBody()).contains("user");

        // Remove member as owner
        ResponseEntity<String> del = clinician.exchange(url("/cases/" + caseId + "/members/user"), HttpMethod.DELETE,
                new HttpEntity<>(null, headers), String.class);
        assertThat(del.getStatusCode().value()).isEqualTo(204);

        // List again: should not contain user
        ResponseEntity<String> list2 = clinician.getForEntity(url("/cases/" + caseId + "/members"), String.class);
        assertThat(list2.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list2.getBody()).doesNotContain("\"username\":\"user\"");
    }
}
