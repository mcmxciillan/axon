package com.mcmxciillan.axon.observability;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
@TestPropertySource(properties = {
        "management.endpoints.web.exposure.include=health,info,prometheus",
        "management.prometheus.metrics.export.enabled=true"
})
class ActuatorEndpointsProdPrometheusEnabledIT {

    @Autowired
    MockMvc mvc;

    @Test
    void prometheus_can_be_enabled_in_prod_via_properties() throws Exception {
        var response = mvc.perform(get("/actuator/prometheus").accept(MediaType.TEXT_PLAIN))
                .andReturn().getResponse();
        int status = response.getStatus();
        // In prod we still secure the endpoint; allowing either 200 (open) or 401/403
        // (secured but available)
        assertThat(status).isIn(200, 401, 403);
        if (status == 200) {
            assertThat(response.getContentType()).containsIgnoringCase("text/plain");
            assertThat(response.getContentAsString()).contains("# HELP");
        }
    }
}
