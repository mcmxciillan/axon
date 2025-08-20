package com.mcmxciillan.axon.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "organizations", indexes = {
        @Index(name = "idx_org_name", columnList = "name", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Organization {
    @Id
    private String id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String createdBy;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrganizationJoinPolicy joinPolicy = OrganizationJoinPolicy.OPEN;

    public static Organization create(String name, String createdBy) {
        Organization o = new Organization();
        o.id = UUID.randomUUID().toString();
        o.name = name;
        o.createdBy = createdBy;
        o.createdAt = Instant.now();
        o.joinPolicy = OrganizationJoinPolicy.OPEN;
        return o;
    }
}
