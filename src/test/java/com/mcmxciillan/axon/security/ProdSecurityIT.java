package com.mcmxciillan.axon.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.mcmxciillan.axon.config.ProdSecurityConfig;
import com.mcmxciillan.axon.controller.AuthController;
import com.mcmxciillan.axon.repository.UserAccountRepository;

@WebMvcTest(controllers = AuthController.class)
@Import(ProdSecurityConfig.class)
@ActiveProfiles("prod")
class ProdSecurityIT {

    @Autowired
    MockMvc mvc;

    @Import(AdditionalBeans.class)
    static class ImportConfig {
    }

    @TestConfiguration
    static class AdditionalBeans {
        @Bean
        UserAccountRepository userAccountRepository() {
            return Mockito.mock(UserAccountRepository.class);
        }
    }

    @Test
    void unauthenticatedApiCall_returns401Json() throws Exception {
        mvc.perform(get("/auth/me").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"error\":\"unauthorized\"}"));
    }
}
