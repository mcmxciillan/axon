package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.OrganizationInvite;
import com.mcmxciillan.axon.model.OrganizationInviteId;

public interface OrganizationInviteRepository extends JpaRepository<OrganizationInvite, OrganizationInviteId> {
    List<OrganizationInvite> findByIdOrganizationId(String organizationId);

    boolean existsByIdOrganizationIdAndIdUsername(String organizationId, String username);

    void deleteByIdOrganizationIdAndIdUsername(String organizationId, String username);
}
