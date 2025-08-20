package com.mcmxciillan.axon.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.Case;
import com.mcmxciillan.axon.model.CaseMember;
import com.mcmxciillan.axon.model.CaseNote;
import com.mcmxciillan.axon.model.CaseRole;
import com.mcmxciillan.axon.repository.CaseMemberRepository;
import com.mcmxciillan.axon.repository.CaseNoteRepository;
import com.mcmxciillan.axon.repository.CaseRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CaseService {

    private final CaseRepository cases;
    private final CaseMemberRepository members;
    private final CaseNoteRepository notes;
    private final AuditService audit;
    private final NotificationService notifications;

    @Transactional
    public Case createCase(String title, String owner) {
        Case c = Case.newCase(title, owner);
        cases.save(c);
        // owner is implicitly a member with OWNER role
        members.save(new CaseMember(c.getId(), owner, CaseRole.OWNER));
        audit.addEvent(owner, "CASE_CREATE", "CASE", c.getId(), null);
        return c;
    }

    public boolean canAccess(String caseId, String username) {
        return members.existsByCaseIdAndUsername(caseId, username);
    }

    public java.util.List<CaseMember> listMembers(String caseId, String actor) {
        if (!canAccess(caseId, actor))
            throw new SecurityException("forbidden");
        return members.findByCaseId(caseId);
    }

    @Transactional
    public CaseMember addMember(String caseId, String actor, String username, CaseRole role) {
        // simple ACL: only OWNER can add members
        CaseMember actorMembership = members.findById(new com.mcmxciillan.axon.model.CaseMemberId(caseId, actor))
                .orElse(null);
        if (actorMembership == null || actorMembership.getRole() != CaseRole.OWNER) {
            throw new SecurityException("forbidden");
        }
        CaseMember cm = new CaseMember(caseId, username, role == null ? CaseRole.MEMBER : role);
        CaseMember saved = members.save(cm);
        audit.addEvent(actor, "CASE_MEMBER_ADD", "CASE", caseId, null);
        return saved;
    }

    @Transactional
    public void removeMember(String caseId, String actor, String username) {
        CaseMember actorMembership = members.findById(new com.mcmxciillan.axon.model.CaseMemberId(caseId, actor))
                .orElse(null);
        if (actorMembership == null || actorMembership.getRole() != CaseRole.OWNER) {
            throw new SecurityException("forbidden");
        }
        members.findById(new com.mcmxciillan.axon.model.CaseMemberId(caseId, username))
                .ifPresent(members::delete);
        audit.addEvent(actor, "CASE_MEMBER_REMOVE", "CASE", caseId, null);
    }

    @Transactional
    public CaseNote addNote(String caseId, String author, String content) {
        if (!canAccess(caseId, author))
            throw new SecurityException("forbidden");
        CaseNote n = CaseNote.newNote(caseId, author, content);
        CaseNote saved = notes.save(n);
        audit.addEvent(author, "CASE_NOTE_ADD", "CASE", caseId, null);
        // create mention notifications like @username (exclude author)
        try {
            notifications.createMentions(caseId, saved.getId(), author, content);
        } catch (Exception _) {
            /* best effort */ }
        return saved;
    }
}
