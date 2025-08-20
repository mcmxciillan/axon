package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.OrganizationMember;
import com.mcmxciillan.axon.model.OrganizationMemberId;
import com.mcmxciillan.axon.model.OrgRole;

public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, OrganizationMemberId> {
    List<OrganizationMember> findByIdOrganizationId(String organizationId);

    List<OrganizationMember> findByIdUsername(String username);

    boolean existsByIdOrganizationIdAndIdUsername(String organizationId, String username);

    long countByIdOrganizationIdAndRole(String organizationId, OrgRole role);
}
