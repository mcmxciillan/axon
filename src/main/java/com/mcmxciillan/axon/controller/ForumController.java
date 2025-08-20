package com.mcmxciillan.axon.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.ForumPost;
import com.mcmxciillan.axon.model.ForumThread;
import com.mcmxciillan.axon.service.ForumService;
import com.mcmxciillan.axon.repository.UserAccountRepository;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/forum")
public class ForumController {
    private final ForumService forum;
    private final UserAccountRepository accounts;

    public ForumController(ForumService forum, UserAccountRepository accounts) {
        this.forum = forum;
        this.accounts = accounts;
    }

    public static record CreateThreadRequest(String title, String content, boolean anonymous) {
    }

    public static record ReplyRequest(String content, boolean anonymous) {
    }

    public static record ForumThreadDto(String id, String title, String content, boolean anonymous, Instant createdAt,
            String authorDisplayName) {
    }

    public static record ForumPostDto(String id, String threadId, String content, boolean anonymous, Instant createdAt,
            String authorDisplayName) {
    }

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

    private ForumThreadDto toDto(ForumThread t) {
        String author = t.isAnonymous() ? "Anonymous" : displayNameFor(t.getAuthorUsername());
        return new ForumThreadDto(t.getId(), t.getTitle(), t.getContent(), t.isAnonymous(), t.getCreatedAt(), author);
    }

    private ForumPostDto toDto(ForumPost p) {
        String author = p.isAnonymous() ? "Anonymous" : displayNameFor(p.getAuthorUsername());
        return new ForumPostDto(p.getId(), p.getThreadId(), p.getContent(), p.isAnonymous(), p.getCreatedAt(), author);
    }

    @GetMapping("/threads")
    public Page<ForumThreadDto> listThreads(Pageable pageable) {
        Page<ForumThread> page = forum.listApprovedThreads(pageable);
        List<ForumThreadDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    @GetMapping("/threads/{threadId}")
    public ResponseEntity<ForumThreadDto> getThread(@PathVariable String threadId) {
        return forum.getApprovedThread(threadId)
                .map(t -> ResponseEntity.ok(toDto(t)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/threads/{threadId}/posts")
    public Page<ForumPostDto> listPosts(@PathVariable String threadId, Pageable pageable) {
        Page<ForumPost> page = forum.listApprovedPosts(threadId, pageable);
        List<ForumPostDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    @GetMapping("/threads/{threadId}/posts/all")
    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
    public Page<ForumPostDto> listAllPosts(@PathVariable String threadId, Pageable pageable) {
        Page<ForumPost> page = forum.listAllPosts(threadId, pageable);
        List<ForumPostDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    @GetMapping("/moderation/threads")
    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
    public Page<ForumThreadDto> moderationThreads(
            @org.springframework.web.bind.annotation.RequestParam(name = "author", required = false) String author,
            Pageable pageable) {
        Page<ForumThread> page = forum.listPendingThreads(author, pageable);
        List<ForumThreadDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    @GetMapping("/moderation/posts")
    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
    public Page<ForumPostDto> moderationPosts(
            @org.springframework.web.bind.annotation.RequestParam(name = "author", required = false) String author,
            Pageable pageable) {
        Page<ForumPost> page = forum.listPendingPosts(author, pageable);
        List<ForumPostDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    @PostMapping("/threads")
    public ResponseEntity<ForumThread> createThread(@RequestBody CreateThreadRequest req, Authentication auth) {
        ForumThread t = forum.createThread(req.title(), req.content(), auth.getName(), req.anonymous());
        return ResponseEntity.status(HttpStatus.CREATED).body(t);
    }

    @PostMapping("/threads/{threadId}/posts")
    public ResponseEntity<ForumPost> reply(@PathVariable String threadId, @RequestBody ReplyRequest req,
            Authentication auth) {
        ForumPost p = forum.reply(threadId, req.content(), auth.getName(), req.anonymous());
        return ResponseEntity.status(HttpStatus.CREATED).body(p);
    }

    // Moderation endpoints (admin/clinician only for now)
    @PostMapping("/threads/{id}/approve")
    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
    public ResponseEntity<Void> approveThread(@PathVariable String id) {
        forum.moderateThread(id, ForumThread.ModerationStatus.APPROVED);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/threads/{id}/reject")
    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
    public ResponseEntity<Void> rejectThread(@PathVariable String id) {
        forum.moderateThread(id, ForumThread.ModerationStatus.REJECTED);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/posts/{id}/approve")
    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
    public ResponseEntity<Void> approvePost(@PathVariable String id) {
        forum.moderatePost(id, ForumPost.ModerationStatus.APPROVED);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/posts/{id}/reject")
    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
    public ResponseEntity<Void> rejectPost(@PathVariable String id) {
        forum.moderatePost(id, ForumPost.ModerationStatus.REJECTED);
        return ResponseEntity.noContent().build();
    }
}
