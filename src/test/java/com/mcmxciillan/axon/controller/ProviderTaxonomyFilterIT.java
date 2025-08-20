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
import com.mcmxciillan.axon.model.ProviderTaxonomy;
import com.mcmxciillan.axon.repository.ProviderRepository;
import com.mcmxciillan.axon.repository.ProviderTaxonomyRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProviderTaxonomyFilterIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    ProviderRepository providers;

    @Autowired
    ProviderTaxonomyRepository providerTaxonomies;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @BeforeEach
    void seed() {
        providerTaxonomies.deleteAll();
        providers.deleteAll();

        Provider a = new Provider();
        a.setNpi("1000000001");
        a.setFirstName("ALPHA");
        a.setLastName("ONE");
        a.setCity("RALEIGH");
        a.setState("NC");
        a.setZipcode("27526");
        Provider b = new Provider();
        b.setNpi("1000000002");
        b.setFirstName("BETA");
        b.setLastName("TWO");
        b.setCity("RALEIGH");
        b.setState("NC");
        b.setZipcode("27526");
        Provider c = new Provider();
        c.setNpi("1000000003");
        c.setFirstName("GAMMA");
        c.setLastName("THREE");
        c.setCity("COLUMBIA");
        c.setState("SC");
        c.setZipcode("29201");
        providers.save(a);
        providers.save(b);
        providers.save(c);

        providerTaxonomies.save(new ProviderTaxonomy("1000000001", "103TC0700X", true));
        providerTaxonomies.save(new ProviderTaxonomy("1000000002", "101YM0800X", true));
        providerTaxonomies.save(new ProviderTaxonomy("1000000003", "103TC0700X", true));
    }

    @Test
    void filterBySingleTaxonomy_returnsTwoProviders() {
        ResponseEntity<String> resp = rest.getForEntity(url("/providers?taxonomy=103TC0700X"), String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).contains("\"totalElements\":2");
        assertThat(resp.getBody()).contains("1000000001");
        assertThat(resp.getBody()).contains("1000000003");
    }

    @Test
    void filterByTaxonomyAndState_returnsOneProvider_caseInsensitive() {
        ResponseEntity<String> resp = rest.getForEntity(url("/providers?taxonomy=103tc0700x&state=nc"), String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).contains("\"totalElements\":1");
        assertThat(resp.getBody()).contains("1000000001");
    }
}
