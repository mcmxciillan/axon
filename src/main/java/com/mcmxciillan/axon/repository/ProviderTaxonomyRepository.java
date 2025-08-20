package com.mcmxciillan.axon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mcmxciillan.axon.model.ProviderTaxonomy;
import com.mcmxciillan.axon.model.ProviderTaxonomyId;

@Repository
public interface ProviderTaxonomyRepository extends JpaRepository<ProviderTaxonomy, ProviderTaxonomyId> {
}
