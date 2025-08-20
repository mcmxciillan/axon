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
        "app.jwt.ttl-seconds=120"
})
class AccountControllerIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void profile_update_and_change_password_flow() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "acct@test.example";
        String pass = "password-1";
        // register
        ResponseEntity<Map<String, Object>> reg = rest.exchange(
                url("/auth/register"), HttpMethod.POST,
                new HttpEntity<>(Map.of("firstName", "A", "lastName", "User", "email", email, "password", pass), json),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(reg.getStatusCode().is2xxSuccessful()).isTrue();

        // login and capture cookies
        ResponseEntity<String> login = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", pass), json), String.class);
        assertThat(login.getStatusCode().is2xxSuccessful()).isTrue();
        List<String> setCookies = login.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).isNotNull();
        String jwtCookie = setCookies.stream().filter(s -> s.startsWith("AXON_JWT=")).findFirst().orElse("");
        assertThat(jwtCookie).isNotBlank();
        String jwt = cookieValue(jwtCookie);

        HttpHeaders auth = new HttpHeaders();
        auth.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);
        auth.setContentType(MediaType.APPLICATION_JSON);

        // update profile
        ResponseEntity<Map<String, Object>> prof = rest.exchange(url("/auth/profile"), HttpMethod.POST,
                new HttpEntity<>(Map.of("bio", "Hello", "stateOfLicensure", "NC", "licenseNumber", "123"), auth),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(prof.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(String.valueOf(prof.getBody().get("bio"))).isEqualTo("Hello");

        // change password - wrong current
        ResponseEntity<String> bad = rest.postForEntity(url("/auth/change-password"),
                new HttpEntity<>(Map.of("currentPassword", "oops", "newPassword", "password-2"), auth), String.class);
        assertThat(bad.getStatusCode().value()).isEqualTo(401);

        // change password - weak
        ResponseEntity<String> weak = rest.postForEntity(url("/auth/change-password"),
                new HttpEntity<>(Map.of("currentPassword", pass, "newPassword", "short"), auth), String.class);
        assertThat(weak.getStatusCode().value()).isEqualTo(400);

        // change password - success
        ResponseEntity<Map<String, Object>> ok = rest.exchange(url("/auth/change-password"), HttpMethod.POST,
                new HttpEntity<>(Map.of("currentPassword", pass, "newPassword", "password-2"), auth),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(Boolean.parseBoolean(String.valueOf(ok.getBody().get("ok")))).isTrue();

        // login with new password works
        ResponseEntity<String> login2 = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", "password-2"), json), String.class);
        assertThat(login2.getStatusCode().is2xxSuccessful()).isTrue();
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
