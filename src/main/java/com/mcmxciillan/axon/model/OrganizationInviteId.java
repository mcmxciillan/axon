package com.mcmxciillan.axon.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class OrganizationInviteId implements Serializable {
    @Column(nullable = false)
    private String organizationId;
    @Column(nullable = false)
    private String username;
}
