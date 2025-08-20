package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mcmxciillan.axon.model.CaseTask;

@Repository
public interface CaseTaskRepository extends JpaRepository<CaseTask, String> {
    Page<CaseTask> findByCaseIdOrderByCreatedAtDesc(String caseId, Pageable pageable);

    List<CaseTask> findByCaseId(String caseId);
}
