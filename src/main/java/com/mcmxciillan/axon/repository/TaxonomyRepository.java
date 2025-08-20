package com.mcmxciillan.axon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mcmxciillan.axon.model.Taxonomy;

@Repository
public interface TaxonomyRepository extends JpaRepository<Taxonomy, String> {
}
