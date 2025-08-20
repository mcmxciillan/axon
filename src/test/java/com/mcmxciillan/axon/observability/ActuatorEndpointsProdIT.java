package com.mcmxciillan.axon.observability;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ActuatorEndpointsProdIT {

    @Autowired
    MockMvc mvc;

    @Test
    void health_and_info_are_exposed_in_prod_by_default() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        var resp = mvc.perform(get("/actuator/info").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        assertThat(resp.getContentType()).containsIgnoringCase("application/json");
        String body = resp.getContentAsString();
        assertThat(body).contains("build").contains("version");
    }

    @Test
    void prometheus_is_not_exposed_in_prod_by_default() throws Exception {
        int status = mvc.perform(get("/actuator/prometheus").accept(MediaType.TEXT_PLAIN))
                .andReturn().getResponse().getStatus();
        assertThat(status).isNotEqualTo(200);
    }

    @Test
    void unauthenticated_api_requests_return_json_401_when_accept_json() throws Exception {
        var resp = mvc.perform(get("/orgs").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse();
        String ctype = resp.getContentType();
        assertThat(ctype).containsIgnoringCase("application/json");
        assertThat(resp.getContentAsString()).contains("unauthorized");
    }

    @Test
    void unauthenticated_api_requests_return_401_without_json_body_when_accept_is_html() throws Exception {
        var resp = mvc.perform(get("/orgs").accept(MediaType.TEXT_HTML))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse();
        String ctype = resp.getContentType();
        // For non-JSON Accept we do not enforce JSON content-type/body
        if (ctype != null) {
            assertThat(ctype).doesNotContainIgnoringCase("application/json");
        }
        assertThat(resp.getContentAsString()).doesNotContain("{\"error\":\"unauthorized\"}");
    }
}
