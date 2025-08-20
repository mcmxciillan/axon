package com.mcmxciillan.axon.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.CaseRole;
import com.mcmxciillan.axon.model.CaseTask;
import com.mcmxciillan.axon.model.CaseTaskStatus;
import com.mcmxciillan.axon.repository.CaseMemberRepository;
import com.mcmxciillan.axon.repository.CaseTaskRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CaseTaskService {

    private final CaseMemberRepository members;
    private final CaseTaskRepository tasks;
    private final AuditService audit;

    private boolean canAccess(String caseId, String username) {
        return members.existsByCaseIdAndUsername(caseId, username);
    }

    private boolean isOwner(String caseId, String username) {
        return members.findById(new com.mcmxciillan.axon.model.CaseMemberId(caseId, username))
                .map(m -> m.getRole() == CaseRole.OWNER)
                .orElse(false);
    }

    public Page<CaseTask> list(String caseId, String actor, int page, int size) {
        if (!canAccess(caseId, actor))
            throw new SecurityException("forbidden");
        audit.addEvent(actor, "CASE_TASK_LIST", "CASE", caseId, null);
        return tasks.findByCaseIdOrderByCreatedAtDesc(caseId, PageRequest.of(page, size));
    }

    @Transactional
    public CaseTask add(String caseId, String actor, String title, String assignee, java.time.Instant dueAt) {
        if (!canAccess(caseId, actor))
            throw new SecurityException("forbidden");
        CaseTask t = CaseTask.newTask(caseId, title, assignee, dueAt);
        CaseTask saved = tasks.save(t);
        audit.addEvent(actor, "CASE_TASK_ADD", "CASE", caseId, null);
        return saved;
    }

    @Transactional
    public CaseTask updateStatus(String caseId, String actor, String taskId, CaseTaskStatus status) {
        if (!canAccess(caseId, actor))
            throw new SecurityException("forbidden");
        CaseTask t = tasks.findById(taskId).orElseThrow();
        if (!t.getCaseId().equals(caseId))
            throw new SecurityException("forbidden");
        t.setStatus(status);
        CaseTask saved = tasks.save(t);
        audit.addEvent(actor, "CASE_TASK_STATUS", "CASE", caseId, null);
        return saved;
    }

    @Transactional
    public void delete(String caseId, String actor, String taskId) {
        if (!canAccess(caseId, actor))
            throw new SecurityException("forbidden");
        // Only owner can delete tasks to keep it simple
        if (!isOwner(caseId, actor))
            throw new SecurityException("forbidden");
        CaseTask t = tasks.findById(taskId).orElseThrow();
        if (!t.getCaseId().equals(caseId))
            throw new SecurityException("forbidden");
        tasks.delete(t);
        audit.addEvent(actor, "CASE_TASK_DELETE", "CASE", caseId, null);
    }
}
