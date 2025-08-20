package com.mcmxciillan.axon.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "organization_invites", indexes = {
        @Index(name = "idx_org_invites_org", columnList = "organizationId"),
        @Index(name = "idx_org_invites_user", columnList = "username")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationInvite {

    @EmbeddedId
    private OrganizationInviteId id;

    @Column(nullable = false)
    private String invitedBy;

    @Column(nullable = false)
    private Instant invitedAt = Instant.now();

    public static OrganizationInvite of(String orgId, String username, String invitedBy) {
        OrganizationInvite i = new OrganizationInvite();
        i.id = new OrganizationInviteId(orgId, username);
        i.invitedBy = invitedBy;
        i.invitedAt = Instant.now();
        return i;
    }
}
