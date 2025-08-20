package com.mcmxciillan.axon.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://example.com"
})
class CorsProdIT {

    @Autowired
    MockMvc mvc;

    @Test
    void allows_configured_origin_on_public_route() throws Exception {
        var resp = mvc.perform(get("/").header("Origin", "http://example.com"))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        String acao = resp.getHeader("Access-Control-Allow-Origin");
        assertThat(acao).isEqualTo("http://example.com");
    }

    @Test
    void blocks_unconfigured_origin_on_preflight_request() throws Exception {
        var resp = mvc.perform(options("/")
                .header("Origin", "http://not-allowed.com")
                .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andReturn().getResponse();
        // Should not reflect the origin for disallowed domains
        assertThat(resp.getHeader("Access-Control-Allow-Origin")).isNull();
    }

}
