package com.mcmxciillan.axon.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.Case;
import com.mcmxciillan.axon.model.CaseMember;
import com.mcmxciillan.axon.model.CaseNote;
import com.mcmxciillan.axon.model.CaseRole;
import com.mcmxciillan.axon.repository.CaseNoteRepository;
import com.mcmxciillan.axon.repository.CaseRepository;
import com.mcmxciillan.axon.service.CaseService;
import com.mcmxciillan.axon.service.ConsentService;
import com.mcmxciillan.axon.service.AuditService;
import com.mcmxciillan.axon.repository.UserAccountRepository;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cases")
@RequiredArgsConstructor
public class CaseController {

    private final CaseService caseService;
    private final CaseRepository caseRepository;
    private final CaseNoteRepository caseNotes;
    private final ConsentService consentService;
    private final AuditService audit;
    private final UserAccountRepository accounts;

    private String displayNameFor(String username) {
        if (username == null || username.isBlank())
            return "";
        return accounts.findByEmail(username.toLowerCase()).map(u -> {
            String first = u.getFirstName() == null ? "" : u.getFirstName().trim();
            String last = u.getLastName() == null ? "" : u.getLastName().trim();
            String combined = (first + " " + last).trim();
            if (!combined.isBlank())
                return combined;
            String n = u.getName();
            return (n == null || n.isBlank()) ? username : n;
        }).orElse(username);
    }

    public static record MemberDto(String username, String role, String displayName) {
    }

    public static record CaseNoteDto(String id, String caseId, String author, String authorDisplayName, String content,
            java.time.Instant createdAt) {
    }

    @PostMapping
    public ResponseEntity<Object> create(@RequestBody CreateCaseRequest req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        Case c = caseService.createCase(req.title, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(c);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> get(@PathVariable String id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!caseService.canAccess(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (!consentService.isConsentSatisfiedForUser(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return caseRepository.findById(id)
                .<ResponseEntity<Object>>map(c -> {
                    audit.addEvent(auth.getName(), "CASE_READ", "CASE", id, null);
                    return ResponseEntity.ok(c);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<Object> addMember(@PathVariable String id, @RequestBody AddMemberRequest req,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            CaseMember cm = caseService.addMember(id, auth.getName(), req.username, req.role);
            MemberDto dto = new MemberDto(cm.getUsername(), cm.getRole().name(), displayNameFor(cm.getUsername()));
            return ResponseEntity.status(HttpStatus.CREATED).body(dto);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<Object> listMembers(@PathVariable String id, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            var members = caseService.listMembers(id, auth.getName());
            audit.addEvent(auth.getName(), "CASE_MEMBERS_LIST", "CASE", id, null);
            java.util.List<MemberDto> dto = members.stream()
                    .map(m -> new MemberDto(m.getUsername(), m.getRole().name(), displayNameFor(m.getUsername())))
                    .toList();
            return ResponseEntity.ok(dto);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @DeleteMapping("/{id}/members/{username}")
    public ResponseEntity<Object> removeMember(@PathVariable String id, @PathVariable String username,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            caseService.removeMember(id, auth.getName(), username);
            return ResponseEntity.noContent().build();
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping("/{id}/notes")
    public ResponseEntity<Object> addNote(@PathVariable String id, @RequestBody AddNoteRequest req,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!consentService.isConsentSatisfiedForUser(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            CaseNote note = caseService.addNote(id, auth.getName(), req.content);
            CaseNoteDto dto = new CaseNoteDto(note.getId(), note.getCaseId(), note.getAuthor(),
                    displayNameFor(note.getAuthor()), note.getContent(), note.getCreatedAt());
            return ResponseEntity.status(HttpStatus.CREATED).body(dto);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @GetMapping("/{id}/notes")
    public ResponseEntity<Object> listNotes(@PathVariable String id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!caseService.canAccess(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if (!consentService.isConsentSatisfiedForUser(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        Page<CaseNote> notes = caseNotes.findByCaseIdOrderByCreatedAtDesc(id, PageRequest.of(page, size));
        audit.addEvent(auth.getName(), "CASE_NOTES_LIST", "CASE", id, null);
        java.util.List<CaseNoteDto> dto = notes.stream()
                .map(n -> new CaseNoteDto(n.getId(), n.getCaseId(), n.getAuthor(), displayNameFor(n.getAuthor()),
                        n.getContent(), n.getCreatedAt()))
                .toList();
        Page<CaseNoteDto> pageDto = new PageImpl<>(dto, notes.getPageable(), notes.getTotalElements());
        return ResponseEntity.ok(pageDto);
    }

    @Data
    public static class CreateCaseRequest {
        private String title;
    }

    @Data
    public static class AddMemberRequest {
        private String username;
        private CaseRole role;
    }

    @Data
    public static class AddNoteRequest {
        private String content;
    }
}
