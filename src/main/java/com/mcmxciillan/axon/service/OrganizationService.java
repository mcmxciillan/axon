package com.mcmxciillan.axon.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.OrgRole;
import com.mcmxciillan.axon.model.Organization;
import com.mcmxciillan.axon.model.OrganizationJoinPolicy;
import com.mcmxciillan.axon.model.OrganizationMember;
import com.mcmxciillan.axon.model.OrganizationMemberId;
import com.mcmxciillan.axon.model.OrganizationInvite;
import com.mcmxciillan.axon.repository.OrganizationMemberRepository;
import com.mcmxciillan.axon.repository.OrganizationRepository;
import com.mcmxciillan.axon.repository.OrganizationInviteRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository orgs;
    private final OrganizationMemberRepository members;
    private final OrganizationInviteRepository invites;
    private final AuditService audit;

    @Transactional
    public Organization create(String name, String creator) {
        // Prevent duplicate names early (unique index exists as a backstop)
        if (orgs.findByNameIgnoreCase(name).isPresent()) {
            throw new IllegalStateException("name-taken");
        }
        Organization o = Organization.create(name, creator);
        Organization saved = orgs.save(o);
        members.save(OrganizationMember.of(saved.getId(), creator, OrgRole.ADMIN));
        audit.addEvent(creator, "ORG_CREATE", "ORG", saved.getId(), null);
        audit.addEvent(creator, "ORG_MEMBER_ADD", "ORG", saved.getId(), null);
        return saved;
    }

    public List<Organization> listAll() {
        return orgs.findAll();
    }

    public List<OrganizationMember> listMembers(String orgId) {
        return members.findByIdOrganizationId(orgId);
    }

    public List<OrganizationMember> listMine(String username) {
        return members.findByIdUsername(username);
    }

    public List<Organization> listForUser(String username) {
        return orgs.findAllById(
                members.findByIdUsername(username)
                        .stream()
                        .map(m -> m.getId().getOrganizationId())
                        .toList());
    }

    @Transactional
    public OrganizationMember join(String orgId, String username) {
        Organization o = orgs.findById(orgId).orElseThrow();
        if (members.existsByIdOrganizationIdAndIdUsername(orgId, username))
            return null; // already member
        if (o.getJoinPolicy() == OrganizationJoinPolicy.INVITE_ONLY)
            throw new SecurityException("invite-only");
        OrganizationMember m = members.save(OrganizationMember.of(orgId, username, OrgRole.MEMBER));
        audit.addEvent(username, "ORG_JOIN", "ORG", orgId, null);
        return m;
    }

    @Transactional
    public Organization setJoinPolicy(String orgId, String actor, OrganizationJoinPolicy policy) {
        // Only admins can change policy
        boolean isAdmin = members
                .findById(new OrganizationMemberId(orgId, actor))
                .map(m -> m.getRole() == OrgRole.ADMIN)
                .orElse(false);
        if (!isAdmin)
            throw new SecurityException("forbidden");
        Organization o = orgs.findById(orgId).orElseThrow();
        o.setJoinPolicy(policy);
        Organization saved = orgs.save(o);
        audit.addEvent(actor, "ORG_POLICY_UPDATE", "ORG", orgId, null);
        return saved;
    }

    @Transactional
    public OrganizationInvite invite(String orgId, String actor, String username) {
        // Only admins can invite
        boolean isAdmin = members
                .findById(new OrganizationMemberId(orgId, actor))
                .map(m -> m.getRole() == OrgRole.ADMIN)
                .orElse(false);
        if (!isAdmin)
            throw new SecurityException("forbidden");
        if (members.existsByIdOrganizationIdAndIdUsername(orgId, username))
            return null;
        if (invites.existsByIdOrganizationIdAndIdUsername(orgId, username))
            return null;
        OrganizationInvite inv = invites.save(OrganizationInvite.of(orgId, username, actor));
        audit.addEvent(actor, "ORG_INVITE_CREATE", "ORG", orgId, username);
        return inv;
    }

    @Transactional
    public OrganizationMember acceptInvite(String orgId, String username) {
        if (!invites.existsByIdOrganizationIdAndIdUsername(orgId, username))
            throw new SecurityException("no-invite");
        invites.deleteByIdOrganizationIdAndIdUsername(orgId, username);
        OrganizationMember m = members.save(OrganizationMember.of(orgId, username, OrgRole.MEMBER));
        audit.addEvent(username, "ORG_INVITE_ACCEPT", "ORG", orgId, null);
        return m;
    }

    public List<OrganizationInvite> listInvites(String orgId, String actor) {
        boolean isAdmin = members
                .findById(new OrganizationMemberId(orgId, actor))
                .map(m -> m.getRole() == OrgRole.ADMIN)
                .orElse(false);
        if (!isAdmin)
            throw new SecurityException("forbidden");
        return invites.findByIdOrganizationId(orgId);
    }

    @Transactional
    public void revokeInvite(String orgId, String actor, String username) {
        boolean isAdmin = members
                .findById(new OrganizationMemberId(orgId, actor))
                .map(m -> m.getRole() == OrgRole.ADMIN)
                .orElse(false);
        if (!isAdmin)
            throw new SecurityException("forbidden");
        if (invites.existsByIdOrganizationIdAndIdUsername(orgId, username)) {
            invites.deleteByIdOrganizationIdAndIdUsername(orgId, username);
            audit.addEvent(actor, "ORG_INVITE_REVOKE", "ORG", orgId, username);
        }
    }

    @Transactional
    public void leave(String orgId, String username) {
        OrganizationMemberId id = new OrganizationMemberId(orgId, username);
        OrganizationMember m = members.findById(id).orElse(null);
        if (m == null)
            return; // idempotent
        if (m.getRole() == OrgRole.ADMIN) {
            long admins = members.countByIdOrganizationIdAndRole(orgId, OrgRole.ADMIN);
            if (admins <= 1)
                throw new SecurityException("last-admin");
        }
        members.deleteById(id);
        audit.addEvent(username, "ORG_MEMBER_LEAVE", "ORG", orgId, null);
    }

    @Transactional
    public void removeMember(String orgId, String actor, String targetUsername) {
        boolean isAdmin = members
                .findById(new OrganizationMemberId(orgId, actor))
                .map(m -> m.getRole() == OrgRole.ADMIN)
                .orElse(false);
        if (!isAdmin)
            throw new SecurityException("forbidden");
        OrganizationMemberId id = new OrganizationMemberId(orgId, targetUsername);
        OrganizationMember m = members.findById(id).orElse(null);
        if (m == null)
            return;
        if (m.getRole() == OrgRole.ADMIN) {
            long admins = members.countByIdOrganizationIdAndRole(orgId, OrgRole.ADMIN);
            if (admins <= 1)
                throw new SecurityException("last-admin");
        }
        members.deleteById(id);
        audit.addEvent(actor, "ORG_MEMBER_REMOVE", "ORG", orgId, targetUsername);
    }

    @Transactional
    public OrganizationMember setRole(String orgId, String actor, String targetUsername, OrgRole newRole) {
        boolean isAdmin = members
                .findById(new OrganizationMemberId(orgId, actor))
                .map(m -> m.getRole() == OrgRole.ADMIN)
                .orElse(false);
        if (!isAdmin)
            throw new SecurityException("forbidden");
        OrganizationMemberId id = new OrganizationMemberId(orgId, targetUsername);
        OrganizationMember m = members.findById(id).orElseThrow();
        if (m.getRole() == OrgRole.ADMIN && newRole != OrgRole.ADMIN) {
            long admins = members.countByIdOrganizationIdAndRole(orgId, OrgRole.ADMIN);
            if (admins <= 1)
                throw new SecurityException("last-admin");
        }
        m.setRole(newRole);
        OrganizationMember saved = members.save(m);
        audit.addEvent(actor, "ORG_MEMBER_ROLE_UPDATE", "ORG", orgId, targetUsername);
        return saved;
    }
}
