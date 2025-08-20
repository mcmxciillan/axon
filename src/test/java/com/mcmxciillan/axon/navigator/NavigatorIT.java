package com.mcmxciillan.axon.navigator;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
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

import com.mcmxciillan.axon.model.NavigatorEntry;
import com.mcmxciillan.axon.repository.NavigatorEntryRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.jwt.enabled=true",
        "app.jwt.secret=test-secret",
        "app.jwt.ttl-seconds=120"
})
class NavigatorIT {

    @LocalServerPort
    int port;
    @Autowired
    TestRestTemplate rest;
    @Autowired
    NavigatorEntryRepository repo;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void submission_requires_verification_and_listing_shows_only_approved() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Unverified user cannot submit
        String u1 = "u1@test.example";
        String pass = "password-1";
        register("U", "One", u1, pass);
        String jwt1 = loginAndJwt(u1, pass, json);
        HttpHeaders h1 = new HttpHeaders();
        h1.setContentType(MediaType.APPLICATION_JSON);
        h1.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt1);
        var subReq = Map.of(
                "insurer", "Blue Cross NC",
                "plan", "PPO",
                "state", "NC",
                "phone", "800-111-2222",
                "url", "https://example.com/blue",
                "notes", "Test entry");
        ResponseEntity<String> subUnverified = rest.postForEntity(url("/navigator"), new HttpEntity<>(subReq, h1),
                String.class);
        assertThat(subUnverified.getStatusCode().value()).isEqualTo(403);

        // Verified user can submit (PENDING)
        String u2 = "u2@test.example";
        register("V", "Two", u2, pass);
        // verify
        rest.postForEntity(url("/auth/verify"), new HttpEntity<>(Map.of("email", u2), json), String.class);
        String jwt2 = loginAndJwt(u2, pass, json);
        HttpHeaders h2 = new HttpHeaders();
        h2.setContentType(MediaType.APPLICATION_JSON);
        h2.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt2);
        ResponseEntity<Map<String, Object>> subVerified = rest.exchange(
                url("/navigator"),
                HttpMethod.POST,
                new HttpEntity<>(subReq, h2),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(subVerified.getStatusCode().value()).isEqualTo(201);
        String id = String.valueOf(subVerified.getBody().get("id"));
        assertThat(id).isNotBlank();

        // Manually approve via repository (simulating moderator)
        NavigatorEntry e = repo.findById(id).orElseThrow();
        e.setStatus(NavigatorEntry.Status.APPROVED);
        repo.save(e);

        // Public listing by state shows approved
        ResponseEntity<List<Map<String, Object>>> listResp = rest.exchange(
                url("/navigator?state=NC"), HttpMethod.GET, new HttpEntity<>(new HttpHeaders()),
                new ParameterizedTypeReference<List<Map<String, Object>>>() {
                });
        assertThat(listResp.getStatusCode().is2xxSuccessful()).isTrue();
        List<Map<String, Object>> items = listResp.getBody();
        assertThat(items).isNotNull();
        assertThat(items.stream().anyMatch(m -> id.equals(String.valueOf(m.get("id"))))).isTrue();

        // Insurer filter works (case-insensitive contains)
        ResponseEntity<List<Map<String, Object>>> listFiltered = rest.exchange(
                URI.create(url("/navigator?state=NC&insurer=cross")), HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()),
                new ParameterizedTypeReference<List<Map<String, Object>>>() {
                });
        assertThat(listFiltered.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(listFiltered.getBody()).isNotNull();
        assertThat(listFiltered.getBody().stream().anyMatch(m -> id.equals(String.valueOf(m.get("id"))))).isTrue();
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

    private String loginAndJwt(String email, String password, HttpHeaders json) {
        ResponseEntity<String> resp = rest.postForEntity(url("/auth/login"),
                new HttpEntity<>(Map.of("email", email, "password", password), json), String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        List<String> setCookies = resp.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).isNotNull();
        String jwtCookie = setCookies.stream().filter(s -> s.startsWith("AXON_JWT=")).findFirst().orElse("");
        assertThat(jwtCookie).isNotBlank();
        return cookieValue(jwtCookie);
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

    @Test
    void mine_endpoint_lists_user_submissions_including_pending_and_filters_by_state() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "mine@test.example";
        String pass = "password-1";
        register("Mine", "User", email, pass);
        // verify to allow submissions
        rest.postForEntity(url("/auth/verify"), new HttpEntity<>(Map.of("email", email), json), String.class);
        String jwt = loginAndJwt(email, pass, json);
        HttpHeaders auth = new HttpHeaders();
        auth.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);
        auth.setContentType(MediaType.APPLICATION_JSON);

        var sub1 = Map.of("insurer", "Acme Health", "plan", "Basic", "state", "NC");
        var sub2 = Map.of("insurer", "Acme Health", "plan", "Plus", "state", "VA");

        ResponseEntity<Map<String, Object>> r1 = rest.exchange(url("/navigator"), HttpMethod.POST,
                new HttpEntity<>(sub1, auth), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(r1.getStatusCode().value()).isEqualTo(201);
        String id1 = String.valueOf(r1.getBody().get("id"));

        ResponseEntity<Map<String, Object>> r2 = rest.exchange(url("/navigator"), HttpMethod.POST,
                new HttpEntity<>(sub2, auth), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(r2.getStatusCode().value()).isEqualTo(201);
        String id2 = String.valueOf(r2.getBody().get("id"));

        // Approve one of them to ensure mix of statuses appears
        NavigatorEntry e1 = repo.findById(id1).orElseThrow();
        e1.setStatus(NavigatorEntry.Status.APPROVED);
        repo.save(e1);

        HttpHeaders h = new HttpHeaders();
        h.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);
        ResponseEntity<List<Map<String, Object>>> mineAll = rest.exchange(url("/navigator/mine"), HttpMethod.GET,
                new HttpEntity<>(h), new ParameterizedTypeReference<List<Map<String, Object>>>() {
                });
        assertThat(mineAll.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(mineAll.getBody()).isNotNull();
        assertThat(mineAll.getBody().stream().anyMatch(m -> id1.equals(String.valueOf(m.get("id"))))).isTrue();
        assertThat(mineAll.getBody().stream().anyMatch(m -> id2.equals(String.valueOf(m.get("id"))))).isTrue();

        ResponseEntity<List<Map<String, Object>>> mineNc = rest.exchange(url("/navigator/mine?state=NC"),
                HttpMethod.GET,
                new HttpEntity<>(h), new ParameterizedTypeReference<List<Map<String, Object>>>() {
                });
        assertThat(mineNc.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(mineNc.getBody()).isNotNull();
        // Only NC item should be present
        assertThat(mineNc.getBody().stream().allMatch(m -> "NC".equals(String.valueOf(m.get("state"))))).isTrue();
    }

    @Test
    void paged_public_endpoint_returns_page_metadata_and_respects_filters() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        // Create a verified user and submit multiple entries in NC for the same insurer
        String email = "paged@test.example";
        String pass = "password-1";
        register("Paged", "User", email, pass);
        rest.postForEntity(url("/auth/verify"), new HttpEntity<>(Map.of("email", email), json), String.class);
        String jwt = loginAndJwt(email, pass, json);
        HttpHeaders auth = new HttpHeaders();
        auth.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);
        auth.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> payload = Map.of(
                "insurer", "Acme Paging",
                "plan", "Standard",
                "state", "NC");

        // Submit 3 entries
        for (int i = 0; i < 3; i++) {
            ResponseEntity<Map<String, Object>> r = rest.exchange(url("/navigator"), HttpMethod.POST,
                    new HttpEntity<>(payload, auth), new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            assertThat(r.getStatusCode().value()).isEqualTo(201);
            String id = String.valueOf(r.getBody().get("id"));
            NavigatorEntry e = repo.findById(id).orElseThrow();
            e.setStatus(NavigatorEntry.Status.APPROVED);
            repo.save(e);
        }

        // Call paged endpoint with size=2 and insurer filter (case-insensitive)
        ResponseEntity<Map<String, Object>> page0 = rest.exchange(
                url("/navigator/page?state=NC&insurer=paging&page=0&size=2"),
                HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(page0.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> body0 = page0.getBody();
        assertThat(body0).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content0 = (List<Map<String, Object>>) body0.get("content");
        assertThat(content0).isNotNull();
        assertThat(content0.size()).isBetween(1, 2);
        Number totalElements = (Number) body0.get("totalElements");
        assertThat(totalElements.longValue()).isGreaterThanOrEqualTo(3L);

        // Next page should exist when size=2 and >=3 total
        ResponseEntity<Map<String, Object>> page1 = rest.exchange(
                url("/navigator/page?state=NC&insurer=paging&page=1&size=2"),
                HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(page1.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> body1 = page1.getBody();
        assertThat(body1).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content1 = (List<Map<String, Object>>) body1.get("content");
        assertThat(content1).isNotNull();
        assertThat(content1.size()).isBetween(1, 2);
    }

    @Test
    void paged_mine_endpoint_returns_page_metadata_and_respects_filters() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        String email = "mine-paged@test.example";
        String pass = "password-1";
        register("MinePaged", "User", email, pass);
        rest.postForEntity(url("/auth/verify"), new HttpEntity<>(Map.of("email", email), json), String.class);
        String jwt = loginAndJwt(email, pass, json);
        HttpHeaders auth = new HttpHeaders();
        auth.set(HttpHeaders.COOKIE, "AXON_JWT=" + jwt);
        auth.setContentType(MediaType.APPLICATION_JSON);

        // Create 3 NC submissions for pagination and 1 VA to validate filter
        for (int i = 0; i < 3; i++) {
            ResponseEntity<Map<String, Object>> r = rest.exchange(url("/navigator"), HttpMethod.POST,
                    new HttpEntity<>(Map.of(
                            "insurer", "Acme Mine",
                            "plan", "P" + i,
                            "state", "NC"), auth),
                    new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            assertThat(r.getStatusCode().value()).isEqualTo(201);
        }
        ResponseEntity<Map<String, Object>> rVa = rest.exchange(url("/navigator"), HttpMethod.POST,
                new HttpEntity<>(Map.of(
                        "insurer", "Acme Mine",
                        "plan", "VA",
                        "state", "VA"), auth),
                new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(rVa.getStatusCode().value()).isEqualTo(201);

        // Page through NC only, size=2
        ResponseEntity<Map<String, Object>> p0 = rest.exchange(
                url("/navigator/mine/page?state=NC&page=0&size=2"), HttpMethod.GET,
                new HttpEntity<>(auth), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(p0.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> b0 = p0.getBody();
        assertThat(b0).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> c0 = (List<Map<String, Object>>) b0.get("content");
        assertThat(c0).isNotNull();
        assertThat(c0.size()).isBetween(1, 2);
        Number totalElements0 = (Number) b0.get("totalElements");
        assertThat(totalElements0.longValue()).isGreaterThanOrEqualTo(3L);

        ResponseEntity<Map<String, Object>> p1 = rest.exchange(
                url("/navigator/mine/page?state=NC&page=1&size=2"), HttpMethod.GET,
                new HttpEntity<>(auth), new ParameterizedTypeReference<Map<String, Object>>() {
                });
        assertThat(p1.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> b1 = p1.getBody();
        assertThat(b1).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> c1 = (List<Map<String, Object>>) b1.get("content");
        assertThat(c1).isNotNull();
        assertThat(c1.size()).isBetween(1, 2);
    }
}
