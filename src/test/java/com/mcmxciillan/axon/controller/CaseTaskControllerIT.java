package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

import com.mcmxciillan.axon.model.Case;
import com.mcmxciillan.axon.model.CaseTaskStatus;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CaseTaskControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private HttpHeaders auth(String username, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(username, password);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @Test
    void owner_can_add_list_update_and_delete_tasks_and_members_can_list_and_update_status() {
        // Create case as clinician (becomes OWNER)
        var create = new CaseController.CreateCaseRequest();
        create.setTitle("Test Case");
        ResponseEntity<Case> created = rest.withBasicAuth("clinician2", "test-clin2")
                .postForEntity(url("/cases"), create, Case.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String caseId = created.getBody().getId();

        // Grant consent so members can access
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> granted = rest.withBasicAuth("clinician2", "test-clin2")
                .postForEntity(url("/cases/" + caseId + "/consents"), new HttpEntity<>("{}", json), String.class);
        assertThat(granted.getStatusCode().is2xxSuccessful()).isTrue();

        // Add a member
        var addMember = new CaseController.AddMemberRequest();
        addMember.setUsername("user");
        addMember.setRole(com.mcmxciillan.axon.model.CaseRole.MEMBER);
        ResponseEntity<String> added = rest.withBasicAuth("clinician2", "test-clin2")
                .postForEntity(url("/cases/" + caseId + "/members"), addMember, String.class);
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Owner adds a task
        var addTask = new com.mcmxciillan.axon.controller.CaseTaskController.AddTaskRequest();
        addTask.setTitle("Do thing");
        addTask.setAssignee("user");
        addTask.setDueAt(Instant.now().plusSeconds(86400));
        ResponseEntity<String> taskResp = rest.withBasicAuth("clinician2", "test-clin2")
                .postForEntity(url("/cases/" + caseId + "/tasks"), addTask, String.class);
        assertThat(taskResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String body = taskResp.getBody();
        assertThat(body).contains("\"title\":\"Do thing\"");

        // List tasks as member
        ResponseEntity<String> list1 = rest.withBasicAuth("user", "test-user")
                .getForEntity(url("/cases/" + caseId + "/tasks?page=0&size=5"), String.class);
        assertThat(list1.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list1.getBody()).contains("\"totalElements\":1");

        // Member updates status
        var setStatus = new com.mcmxciillan.axon.controller.CaseTaskController.SetStatusRequest();
        setStatus.setStatus(CaseTaskStatus.IN_PROGRESS);
        ResponseEntity<String> st = rest.withBasicAuth("user", "test-user")
                .postForEntity(url("/cases/" + caseId + "/tasks/" + extractId(body) + "/status"), setStatus,
                        String.class);
        assertThat(st.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(st.getBody()).contains("IN_PROGRESS");

        // Owner deletes task
        ResponseEntity<Void> del = rest.withBasicAuth("clinician2", "test-clin2")
                .exchange(url("/cases/" + caseId + "/tasks/" + extractId(body)), HttpMethod.DELETE,
                        new HttpEntity<>(auth("clinician2", "test-clin2")), Void.class);
        assertThat(del.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    private String extractId(String json) {
        int idx = json.indexOf("\"id\":\"");
        int start = idx + 6;
        int end = json.indexOf('\"', start);
        return json.substring(start, end);
    }
}
