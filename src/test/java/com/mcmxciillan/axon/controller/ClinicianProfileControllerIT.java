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

import com.mcmxciillan.axon.model.ClinicianProfile;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ClinicianProfileControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void getUnknownProfile_returns404() {
        ResponseEntity<String> resp = rest.getForEntity(url("/profiles/0000000000"), String.class);
        assertThat(resp.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void putRequiresClinicianRole_andSucceedsForClinician() {
        ClinicianProfile body = new ClinicianProfile("1497311658", "bio", "MH", "https://ex.com", "e@example.com");

        // Anonymous should be rejected
        ResponseEntity<String> anonymous = rest.exchange(url("/profiles/1497311658"), HttpMethod.PUT,
                new HttpEntity<>(body), String.class);
        assertThat(anonymous.getStatusCode().value()).isIn(401, 403, 302);

        // With clinician credentials (provided by DevUsersConfig under 'dev' profile)
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<ClinicianProfile> ok = clinician.exchange(url("/profiles/1497311658"), HttpMethod.PUT,
                new HttpEntity<>(body, headers), ClinicianProfile.class);
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(ok.getBody()).isNotNull();
        assertThat(ok.getBody().getNpi()).isEqualTo("1497311658");
    }
}
