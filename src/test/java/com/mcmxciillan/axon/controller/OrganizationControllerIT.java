package com.mcmxciillan.axon.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.mcmxciillan.axon.model.Organization;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class OrganizationControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void create_list_join_flow() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");

        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("Team Alpha");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<Organization> created = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String orgId = created.getBody().getId();

        ResponseEntity<String> list = clinician.getForEntity(url("/orgs"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains("Team Alpha");

        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        ResponseEntity<String> joinResp = user.exchange(url("/orgs/" + orgId + "/join"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(joinResp.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<String> members = clinician.getForEntity(url("/orgs/" + orgId + "/members"), String.class);
        assertThat(members.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(members.getBody()).contains("clinician");
        assertThat(members.getBody()).contains("user");
    }

    @Test
    void invite_only_policy_and_invite_accept_flow() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("Team Beta");
        ResponseEntity<Organization> created = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String orgId = created.getBody().getId();

        // Set policy to invite-only
        OrganizationController.SetPolicyRequest policy = new OrganizationController.SetPolicyRequest();
        policy.setPolicy(com.mcmxciillan.axon.model.OrganizationJoinPolicy.INVITE_ONLY);
        ResponseEntity<String> policyResp = clinician.exchange(url("/orgs/" + orgId + "/policy"), HttpMethod.POST,
                new HttpEntity<>(policy, headers), String.class);
        assertThat(policyResp.getStatusCode().is2xxSuccessful()).isTrue();

        // Attempt normal join should be forbidden
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        ResponseEntity<String> denied = user.exchange(url("/orgs/" + orgId + "/join"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(denied.getStatusCode().value()).isEqualTo(403);

        // Create invite and accept
        OrganizationController.InviteRequest inv = new OrganizationController.InviteRequest();
        inv.setUsername("user");
        ResponseEntity<String> invResp = clinician.exchange(url("/orgs/" + orgId + "/invites"), HttpMethod.POST,
                new HttpEntity<>(inv, headers), String.class);
        assertThat(invResp.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<String> acceptResp = user.exchange(url("/orgs/" + orgId + "/invites/accept"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(acceptResp.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<String> members = clinician.getForEntity(url("/orgs/" + orgId + "/members"), String.class);
        assertThat(members.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(members.getBody()).contains("clinician");
        assertThat(members.getBody()).contains("user");
    }

    @Test
    void creating_duplicate_org_name_returns_conflict() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("Unique Team");
        ResponseEntity<Organization> first = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(first.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<String> dup = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                String.class);
        assertThat(dup.getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void only_admin_can_change_policy_and_invite() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create org as clinician (clinician becomes ADMIN)
        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("Team Admin Gate");
        ResponseEntity<Organization> created = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String orgId = created.getBody().getId();

        // Non-member cannot change policy
        OrganizationController.SetPolicyRequest policy = new OrganizationController.SetPolicyRequest();
        policy.setPolicy(com.mcmxciillan.axon.model.OrganizationJoinPolicy.INVITE_ONLY);
        ResponseEntity<String> denied1 = user.exchange(url("/orgs/" + orgId + "/policy"), HttpMethod.POST,
                new HttpEntity<>(policy, headers), String.class);
        assertThat(denied1.getStatusCode().value()).isEqualTo(403);

        // Join as normal member (policy is OPEN by default)
        ResponseEntity<String> joinResp = user.exchange(url("/orgs/" + orgId + "/join"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(joinResp.getStatusCode().value()).isEqualTo(201);

        // Member (not admin) still cannot change policy
        ResponseEntity<String> denied2 = user.exchange(url("/orgs/" + orgId + "/policy"), HttpMethod.POST,
                new HttpEntity<>(policy, headers), String.class);
        assertThat(denied2.getStatusCode().value()).isEqualTo(403);

        // Member cannot send invites
        OrganizationController.InviteRequest inv = new OrganizationController.InviteRequest();
        inv.setUsername("user2");
        ResponseEntity<String> denied3 = user.exchange(url("/orgs/" + orgId + "/invites"), HttpMethod.POST,
                new HttpEntity<>(inv, headers), String.class);
        assertThat(denied3.getStatusCode().value()).isEqualTo(403);

        // Admin can change policy
        ResponseEntity<String> ok = clinician.exchange(url("/orgs/" + orgId + "/policy"), HttpMethod.POST,
                new HttpEntity<>(policy, headers), String.class);
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void listMine_returns_orgs_for_current_user() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // create two orgs
        OrganizationController.CreateOrgRequest a = new OrganizationController.CreateOrgRequest();
        a.setName("MineA");
        OrganizationController.CreateOrgRequest b = new OrganizationController.CreateOrgRequest();
        b.setName("MineB");
        ResponseEntity<Organization> orgA = clinician.postForEntity(url("/orgs"), new HttpEntity<>(a, headers),
                Organization.class);
        ResponseEntity<Organization> orgB = clinician.postForEntity(url("/orgs"), new HttpEntity<>(b, headers),
                Organization.class);
        assertThat(orgA.getStatusCode().value()).isEqualTo(201);
        assertThat(orgB.getStatusCode().value()).isEqualTo(201);

        // user joins orgB
        ResponseEntity<String> joinResp = user.exchange(url("/orgs/" + orgB.getBody().getId() + "/join"),
                HttpMethod.POST, new HttpEntity<>(headers), String.class);
        assertThat(joinResp.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<String> mineClin = clinician.getForEntity(url("/orgs/mine"), String.class);
        assertThat(mineClin.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(mineClin.getBody()).contains("MineA");

        ResponseEntity<String> mineUser = user.getForEntity(url("/orgs/mine"), String.class);
        assertThat(mineUser.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(mineUser.getBody()).contains("MineB");
    }

    @Test
    void leave_prevents_last_admin_and_allows_after_promotion() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("LeaveGuard");
        ResponseEntity<Organization> created = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String orgId = created.getBody().getId();

        // last admin cannot leave
        ResponseEntity<String> blocked = clinician.exchange(url("/orgs/" + orgId + "/leave"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(blocked.getStatusCode().value()).isEqualTo(409);

        // add a member and promote to admin
        ResponseEntity<String> joinResp = user.exchange(url("/orgs/" + orgId + "/join"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(joinResp.getStatusCode().value()).isEqualTo(201);
        OrganizationController.SetRoleRequest promote = new OrganizationController.SetRoleRequest();
        promote.setRole(com.mcmxciillan.axon.model.OrgRole.ADMIN);
        ResponseEntity<String> setRoleOk = clinician.exchange(url("/orgs/" + orgId + "/members/user/role"),
                HttpMethod.POST, new HttpEntity<>(promote, headers), String.class);
        assertThat(setRoleOk.getStatusCode().is2xxSuccessful()).isTrue();

        // now original admin can leave
        ResponseEntity<String> left = clinician.exchange(url("/orgs/" + orgId + "/leave"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(left.getStatusCode().value()).isEqualTo(204);
    }

    @Test
    void remove_member_requires_admin_and_last_admin_protected() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("Removal");
        ResponseEntity<Organization> created = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String orgId = created.getBody().getId();

        // user joins
        ResponseEntity<String> join = user.exchange(url("/orgs/" + orgId + "/join"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(join.getStatusCode().value()).isEqualTo(201);

        // non-admin cannot remove
        ResponseEntity<String> deny = user.exchange(url("/orgs/" + orgId + "/members/clinician"), HttpMethod.DELETE,
                new HttpEntity<>(headers), String.class);
        assertThat(deny.getStatusCode().value()).isEqualTo(403);

        // last admin cannot be removed (by themselves or by rule)
        ResponseEntity<String> lastAdmin = clinician.exchange(url("/orgs/" + orgId + "/members/clinician"),
                HttpMethod.DELETE, new HttpEntity<>(headers), String.class);
        assertThat(lastAdmin.getStatusCode().value()).isEqualTo(409);

        // admin can remove a member
        ResponseEntity<String> ok = clinician.exchange(url("/orgs/" + orgId + "/members/user"), HttpMethod.DELETE,
                new HttpEntity<>(headers), String.class);
        assertThat(ok.getStatusCode().value()).isEqualTo(204);
    }

    @Test
    void set_role_requires_admin_and_prevents_demote_last_admin() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("RoleGuard");
        ResponseEntity<Organization> created = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String orgId = created.getBody().getId();

        // non-admin cannot set roles
        ResponseEntity<String> join = user.exchange(url("/orgs/" + orgId + "/join"), HttpMethod.POST,
                new HttpEntity<>(headers), String.class);
        assertThat(join.getStatusCode().value()).isEqualTo(201);
        OrganizationController.SetRoleRequest promote = new OrganizationController.SetRoleRequest();
        promote.setRole(com.mcmxciillan.axon.model.OrgRole.ADMIN);
        ResponseEntity<String> deny = user.exchange(url("/orgs/" + orgId + "/members/user/role"), HttpMethod.POST,
                new HttpEntity<>(promote, headers), String.class);
        assertThat(deny.getStatusCode().value()).isEqualTo(403);

        // demoting the last admin forbidden
        OrganizationController.SetRoleRequest demoteSelf = new OrganizationController.SetRoleRequest();
        demoteSelf.setRole(com.mcmxciillan.axon.model.OrgRole.MEMBER);
        ResponseEntity<String> conflict = clinician.exchange(url("/orgs/" + orgId + "/members/clinician/role"),
                HttpMethod.POST, new HttpEntity<>(demoteSelf, headers), String.class);
        assertThat(conflict.getStatusCode().value()).isEqualTo(409);

        // admin can promote other member
        ResponseEntity<String> ok = clinician.exchange(url("/orgs/" + orgId + "/members/user/role"), HttpMethod.POST,
                new HttpEntity<>(promote, headers), String.class);
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void list_and_revoke_invites_is_admin_only() {
        TestRestTemplate clinician = rest.withBasicAuth("clinician", "test-clin");
        TestRestTemplate user = rest.withBasicAuth("user", "test-user");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        OrganizationController.CreateOrgRequest req = new OrganizationController.CreateOrgRequest();
        req.setName("InvitesOps");
        ResponseEntity<Organization> created = clinician.postForEntity(url("/orgs"), new HttpEntity<>(req, headers),
                Organization.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String orgId = created.getBody().getId();

        // non-admin cannot list invites
        ResponseEntity<String> deniedList = user.getForEntity(url("/orgs/" + orgId + "/invites"), String.class);
        assertThat(deniedList.getStatusCode().value()).isEqualTo(403);

        // admin invites user2 and sees it in list
        OrganizationController.InviteRequest inv = new OrganizationController.InviteRequest();
        inv.setUsername("user2");
        ResponseEntity<String> createdInv = clinician.exchange(url("/orgs/" + orgId + "/invites"), HttpMethod.POST,
                new HttpEntity<>(inv, headers), String.class);
        assertThat(createdInv.getStatusCode().value()).isEqualTo(201);
        ResponseEntity<String> list = clinician.getForEntity(url("/orgs/" + orgId + "/invites"), String.class);
        assertThat(list.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(list.getBody()).contains("user2");

        // revoke invite
        ResponseEntity<String> revoked = clinician.exchange(url("/orgs/" + orgId + "/invites/user2"), HttpMethod.DELETE,
                new HttpEntity<>(headers), String.class);
        assertThat(revoked.getStatusCode().value()).isEqualTo(204);
        ResponseEntity<String> listAfter = clinician.getForEntity(url("/orgs/" + orgId + "/invites"), String.class);
        assertThat(listAfter.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(listAfter.getBody()).doesNotContain("user2");
    }
}
