package com.mcmxciillan.axon.navigator;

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
        "app.dev.moderator.pass=test-mod"
})
class NavigatorModerationIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private void register(String first, String last, String email, String password) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map<String, Object>> reg = rest.exchange(
                url("/auth/register"), HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", first, "lastName", last, "email", email, "password", password), h),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(reg.getStatusCode().is2xxSuccessful()).isTrue();
    }

    private String loginAndJwt(String email, String password) {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> resp = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", password), json), String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        List<String> setCookies = resp.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).isNotNull();
        String jwtCookie = setCookies.stream().filter(s -> s.startsWith("AXON_JWT=")).findFirst().orElse("");
        assertThat(jwtCookie).isNotBlank();
        int start = jwtCookie.indexOf('=');
        int end = jwtCookie.indexOf(';');
        if (start < 0)
            return "";
        if (end < 0)
            end = jwtCookie.length();
        return jwtCookie.substring(start + 1, end);
    }

    @Test
    void paged_pending_endpoint_requires_moderator_and_returns_page_metadata() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create verified user and submit 3 pending entries (2 in NC, 1 in VA)
        String email = "pending@test.example";
        String pass = "password-1";
        register("Pending", "User", email, pass);
        rest.postForEntity(url("/auth/verify"), new HttpEntity<>(Map.of("email", email), json), String.class);
        String jwt = loginAndJwt(email, pass);

        HttpHeaders auth = new HttpHeaders();
        auth.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);
        auth.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<Map<String, Object>> r1 = rest.exchange(url("/navigator"), HttpMethod.POST,
                new HttpEntity<>(Map.of("insurer", "Pending Inc", "plan", "P1", "state", "NC"), auth),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(r1.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<Map<String, Object>> r2 = rest.exchange(url("/navigator"), HttpMethod.POST,
                new HttpEntity<>(Map.of("insurer", "Pending Inc", "plan", "P2", "state", "NC"), auth),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(r2.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<Map<String, Object>> r3 = rest.exchange(url("/navigator"), HttpMethod.POST,
                new HttpEntity<>(Map.of("insurer", "Pending Inc", "plan", "VA", "state", "VA"), auth),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(r3.getStatusCode().value()).isEqualTo(201);

        // Moderator can view pending paged; filter by state=NC and size=1 to ensure
        // multiple pages
        TestRestTemplate moderator = rest.withBasicAuth("moderator", "test-mod");
        ResponseEntity<Map<String, Object>> p0 = moderator.exchange(
                url("/navigator/pending/page?state=NC&page=0&size=1"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(p0.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> b0 = p0.getBody();
        assertThat(b0).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> c0 = (List<Map<String, Object>>) b0.get("content");
        assertThat(c0).isNotNull().hasSize(1);
        Number totalElements = (Number) b0.get("totalElements");
        assertThat(totalElements.longValue()).isGreaterThanOrEqualTo(2L);

        ResponseEntity<Map<String, Object>> p1 = moderator.exchange(
                url("/navigator/pending/page?state=NC&page=1&size=1"), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(p1.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> b1 = p1.getBody();
        assertThat(b1).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> c1 = (List<Map<String, Object>>) b1.get("content");
        assertThat(c1).isNotNull().hasSize(1);
    }
}
