package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.CaseAttachment;

public interface CaseAttachmentRepository extends JpaRepository<CaseAttachment, String> {
    List<CaseAttachment> findTop10ByCaseIdOrderByUploadedAtDesc(String caseId);
}
