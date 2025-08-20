package com.mcmxciillan.axon.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.Case;

public interface CaseRepository extends JpaRepository<Case, String> {
}
