package com.mcmxciillan.axon.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "organization_members", indexes = {
        @Index(name = "idx_org_members_org", columnList = "organizationId"),
        @Index(name = "idx_org_members_user", columnList = "username")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationMember {

    @EmbeddedId
    private OrganizationMemberId id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrgRole role;

    @Column(nullable = false)
    private Instant joinedAt = Instant.now();

    public static OrganizationMember of(String orgId, String username, OrgRole role) {
        OrganizationMember m = new OrganizationMember();
        m.id = new OrganizationMemberId(orgId, username);
        m.role = role;
        m.joinedAt = Instant.now();
        return m;
    }
}
