package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.jwt.enabled=true",
        "app.jwt.secret=test-secret",
        "app.jwt.ttl-seconds=120",
        "app.auth.ratelimit.verify.capacity=1",
        "app.auth.ratelimit.verify.window-seconds=300"
})
class AccountVerifyRateLimitIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void verification_request_is_rate_limited() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        String email = "vrl@test.example";
        String pass = "password-1";
        // register
        ResponseEntity<Map<String, Object>> reg = rest.exchange(url("/auth/register"), HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", "V", "lastName", "RL", "email", email, "password", pass), json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(reg.getStatusCode().is2xxSuccessful()).isTrue();

        // login
        ResponseEntity<String> login = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", pass), json), String.class);
        assertThat(login.getStatusCode().is2xxSuccessful()).isTrue();
        List<String> setCookies = login.getHeaders().get(HttpHeaders.SET_COOKIE);
        String jwtCookie = setCookies.stream().filter(s -> s.startsWith("AXON_JWT=")).findFirst().orElse("");
        assertThat(jwtCookie).isNotBlank();
        String jwt = cookieValue(jwtCookie);
        HttpHeaders auth = new HttpHeaders();
        auth.setContentType(MediaType.APPLICATION_JSON);
        auth.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);

        // first request ok
        ResponseEntity<Map<String, Object>> ok = rest.exchange(url("/auth/verify/request"), HttpMethod.POST,
                new HttpEntity<>(Map.of(), auth), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();

        // second is 429 with retry-after
        ResponseEntity<String> second = rest.postForEntity(url("/auth/verify/request"),
                new HttpEntity<>(Map.of(), auth), String.class);
        assertThat(second.getStatusCode().value()).isEqualTo(429);
        assertThat(second.getHeaders().getFirst("Retry-After")).isNotBlank();
    }

    private static String cookieValue(String setCookie) {
        int start = setCookie.indexOf('=');
        int end = setCookie.indexOf(';');
        if (start < 0)
            return "";
        if (end < 0)
            end = setCookie.length();
        return setCookie.substring(start + 1, end);
    }
}
