package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.mcmxciillan.axon.model.Provider;
import com.mcmxciillan.axon.repository.ProviderRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProviderControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    ProviderRepository providers;

    @BeforeEach
    void seed() {
        providers.deleteAll();
        Provider p = new Provider();
        p.setNpi("1497311658");
        p.setFirstName("KAITLIN");
        p.setLastName("THERIEN");
        p.setSex('F');
        p.setCredential("M.S");
        p.setStatus('A');
        p.setAddress("1633 KAURI CLIFFS DR");
        p.setCity("FUQUAY VARINA");
        p.setState("NC");
        p.setZipcode("27526");
        p.setPhoneNumber("401-595-6332");
        providers.save(p);
    }

    @Test
    void getByNpi() {
        ResponseEntity<Provider> resp = rest.getForEntity(url("/providers/1497311658"), Provider.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getFirstName()).isEqualTo("KAITLIN");
    }

    @Test
    void searchByZipcode_caseInsensitive() {
        ResponseEntity<String> resp = rest.getForEntity(url("/providers?zipcode=27526&page=0&size=5"), String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).contains("\"totalElements\":1");
    }

    @Test
    void searchByCityAndState_caseInsensitive() {
        ResponseEntity<String> resp = rest.getForEntity(url("/providers?city=fuquay varina&state=nc"), String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).contains("\"totalElements\":1");
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
