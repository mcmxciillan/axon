package com.mcmxciillan.axon.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.Organization;
import com.mcmxciillan.axon.model.OrganizationMember;
import com.mcmxciillan.axon.model.OrganizationJoinPolicy;
import com.mcmxciillan.axon.model.OrganizationInvite;
import com.mcmxciillan.axon.service.OrganizationService;
import com.mcmxciillan.axon.repository.UserAccountRepository;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/orgs")
@RequiredArgsConstructor
public class OrganizationController {
    private static final String LAST_ADMIN = "last-admin";

    private final OrganizationService orgs;
    private final UserAccountRepository users;

    @PostMapping
    public ResponseEntity<Object> create(@RequestBody CreateOrgRequest req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (req == null || req.name == null || req.name.isBlank())
            return ResponseEntity.badRequest().body("name required");
        try {
            Organization o = orgs.create(req.name.trim(), auth.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(o);
        } catch (IllegalStateException e) {
            if ("name-taken".equals(e.getMessage()))
                return ResponseEntity.status(HttpStatus.CONFLICT).body("name taken");
            throw e;
        }
    }

    @GetMapping
    public ResponseEntity<List<Organization>> list(Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(orgs.listAll());
    }

    @GetMapping("/mine")
    public ResponseEntity<Object> listMine(Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(orgs.listForUser(auth.getName()));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<Object> members(@PathVariable String id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        var list = orgs.listMembers(id).stream().map(m -> new MemberDto(
                m.getId().getUsername(),
                displayNameFor(m.getId().getUsername()),
                m.getRole(),
                m.getJoinedAt().toString()))
                .toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<Object> join(@PathVariable String id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            OrganizationMember m = orgs.join(id, auth.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(m);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("invite-only");
        }
    }

    @PostMapping("/{id}/policy")
    public ResponseEntity<Object> setPolicy(@PathVariable String id, @RequestBody SetPolicyRequest req,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            Organization updated = orgs.setJoinPolicy(id, auth.getName(), req.getPolicy());
            return ResponseEntity.ok(updated);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping("/{id}/invites")
    public ResponseEntity<Object> invite(@PathVariable String id, @RequestBody InviteRequest req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            OrganizationInvite inv = orgs.invite(id, auth.getName(), req.getUsername());
            return ResponseEntity.status(HttpStatus.CREATED).body(inv);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @GetMapping("/{id}/invites")
    public ResponseEntity<Object> invites(@PathVariable String id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            var list = orgs.listInvites(id, auth.getName()).stream()
                    .map(inv -> new InviteDto(inv.getId().getUsername(), displayNameFor(inv.getId().getUsername()),
                            inv.getInvitedBy(), displayNameFor(inv.getInvitedBy()), inv.getInvitedAt().toString()))
                    .toList();
            return ResponseEntity.ok(list);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @DeleteMapping("/{id}/invites/{username}")
    public ResponseEntity<Object> revokeInvite(@PathVariable String id, @PathVariable String username,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            orgs.revokeInvite(id, auth.getName(), username);
            return ResponseEntity.noContent().build();
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<Object> leave(@PathVariable String id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            orgs.leave(id, auth.getName());
            return ResponseEntity.noContent().build();
        } catch (SecurityException e) {
            if (LAST_ADMIN.equals(e.getMessage()))
                return ResponseEntity.status(HttpStatus.CONFLICT).body("cannot remove last admin");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @DeleteMapping("/{id}/members/{username}")
    public ResponseEntity<Object> removeMember(@PathVariable String id, @PathVariable String username,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            orgs.removeMember(id, auth.getName(), username);
            return ResponseEntity.noContent().build();
        } catch (SecurityException e) {
            if (LAST_ADMIN.equals(e.getMessage()))
                return ResponseEntity.status(HttpStatus.CONFLICT).body("cannot remove last admin");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping("/{id}/members/{username}/role")
    public ResponseEntity<Object> setRole(@PathVariable String id, @PathVariable String username,
            @RequestBody SetRoleRequest req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            OrganizationMember m = orgs.setRole(id, auth.getName(), username, req.getRole());
            return ResponseEntity.ok(m);
        } catch (SecurityException e) {
            if (LAST_ADMIN.equals(e.getMessage()))
                return ResponseEntity.status(HttpStatus.CONFLICT).body("cannot demote last admin");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping("/{id}/invites/accept")
    public ResponseEntity<Object> accept(@PathVariable String id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            OrganizationMember m = orgs.acceptInvite(id, auth.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(m);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("no-invite");
        }
    }

    @Data
    public static class CreateOrgRequest {
        private String name;
    }

    @Data
    public static class SetPolicyRequest {
        private OrganizationJoinPolicy policy;
    }

    @Data
    public static class InviteRequest {
        private String username;
    }

    @Data
    public static class SetRoleRequest {
        private com.mcmxciillan.axon.model.OrgRole role;
    }

    @Data
    @lombok.AllArgsConstructor
    public static class MemberDto {
        private String username;
        private String displayName;
        private com.mcmxciillan.axon.model.OrgRole role;
        private String joinedAt;
    }

    @Data
    @lombok.AllArgsConstructor
    public static class InviteDto {
        private String username;
        private String displayName;
        private String invitedBy;
        private String invitedByDisplayName;
        private String invitedAt;
    }

    private String displayNameFor(String username) {
        return users.findByEmail(username.toLowerCase())
                .map(u -> {
                    String fn = u.getFirstName() == null ? "" : u.getFirstName().trim();
                    String ln = u.getLastName() == null ? "" : u.getLastName().trim();
                    String full = (fn + " " + ln).trim();
                    if (full.isBlank()) {
                        return (u.getName() == null) ? username : u.getName();
                    }
                    return full;
                })
                .orElse(username);
    }
}
