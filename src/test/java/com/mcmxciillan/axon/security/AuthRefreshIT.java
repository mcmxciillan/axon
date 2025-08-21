package com.mcmxciillan.axon.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import com.mcmxciillan.axon.controller.ForumController;
import com.mcmxciillan.axon.model.ForumThread;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.jwt.enabled=true",
        "app.jwt.secret=test-secret",
        "app.jwt.ttl-seconds=60"
})
class AuthRefreshIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void login_refresh_and_access_with_jwt_cookie() {
        String email = "refresh@test.example";
        String password = "test-password";
        // Register
        var register = Map.of(
                "firstName", "Ref",
                "lastName", "Tester",
                "email", email,
                "password", password);
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map<String, Object>> regResp = rest.exchange(
                url("/auth/register"),
                HttpMethod.POST,
                new HttpEntity<>(register, h),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(regResp.getStatusCode().is2xxSuccessful()).isTrue();

        // Login and capture Set-Cookie
        var login = Map.of("email", email, "password", password);
        ResponseEntity<String> loginResp = rest.postForEntity(url("/auth/login"), new HttpEntity<>(login, h),
                String.class);
        assertThat(loginResp.getStatusCode().is2xxSuccessful()).isTrue();
        List<String> setCookies = loginResp.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).isNotNull();
        String refreshCookie = setCookies.stream().filter(s -> s.startsWith("AXON_REFRESH=")).findFirst().orElse(null);
        String jwtCookie = setCookies.stream().filter(s -> s.startsWith("AXON_JWT=")).findFirst().orElse(null);
        assertThat(refreshCookie).isNotBlank();
        assertThat(jwtCookie).isNotBlank();

        String refreshValue = cookieValue(refreshCookie);
        assertThat(refreshValue).isNotBlank();

        // Refresh
        var refreshReq = Map.of("email", email, "refreshToken", refreshValue);
        ResponseEntity<String> refreshResp = rest.postForEntity(url("/auth/refresh"), new HttpEntity<>(refreshReq, h),
                String.class);
        assertThat(refreshResp.getStatusCode().is2xxSuccessful()).isTrue();
        List<String> refreshedSetCookies = refreshResp.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(refreshedSetCookies).isNotNull();
        String newJwtCookie = refreshedSetCookies.stream().filter(s -> s.startsWith("AXON_JWT=")).findFirst()
                .orElse(null);
        assertThat(newJwtCookie).isNotBlank();
        String jwtValue = cookieValue(newJwtCookie);
        assertThat(jwtValue).isNotBlank();

        // Use JWT cookie to access a protected endpoint (create forum thread)
        HttpHeaders authHeaders = new HttpHeaders();
        authHeaders.setContentType(MediaType.APPLICATION_JSON);
        authHeaders.put(HttpHeaders.COOKIE, Arrays.asList("AXON_JWT=" + jwtValue));
        var threadReq = new ForumController.CreateThreadRequest("From Refresh", "hello", false, "");
        ResponseEntity<ForumThread> created = rest.postForEntity(URI.create(url("/forum/threads")),
                new HttpEntity<>(threadReq, authHeaders), ForumThread.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getBody()).isNotNull();
        assertThat(created.getBody().getAuthorUsername()).isEqualTo(email);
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
