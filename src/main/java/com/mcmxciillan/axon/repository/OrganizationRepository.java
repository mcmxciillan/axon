package com.mcmxciillan.axon.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.Organization;

public interface OrganizationRepository extends JpaRepository<Organization, String> {
    Optional<Organization> findByNameIgnoreCase(String name);
}
