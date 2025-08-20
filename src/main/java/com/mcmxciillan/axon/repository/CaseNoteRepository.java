package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.CaseNote;

public interface CaseNoteRepository extends JpaRepository<CaseNote, String> {
    Page<CaseNote> findByCaseIdOrderByCreatedAtDesc(String caseId, Pageable pageable);

    List<CaseNote> findTop10ByCaseIdOrderByCreatedAtDesc(String caseId);
}
