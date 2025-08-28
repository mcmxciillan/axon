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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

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

    public static record CreateThreadRequest(String title, String content, boolean anonymous, String topics) {
    }

    public static record ReplyRequest(String content, boolean anonymous) {
    }

    public static record EditThreadRequest(String title, String content, String topics) {
    }

    public static record EditPostRequest(String content) {
    }

    public static record ForumThreadDto(String id, String title, String content, boolean anonymous, Instant createdAt,
            String authorDisplayName, java.util.List<String> topics) {
    }

    public static record ForumPostDto(String id, String threadId, String content, boolean anonymous, Instant createdAt,
            String authorDisplayName) {
    }

    public static record BookmarkDto(String id, String threadId, Instant createdAt) {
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
        java.util.List<String> topics = t.getTopicsCsv() == null || t.getTopicsCsv().isBlank()
                ? java.util.List.of()
                : java.util.Arrays.stream(t.getTopicsCsv().split(",")).map(String::trim).filter(s -> !s.isEmpty())
                        .toList();
        return new ForumThreadDto(t.getId(), t.getTitle(), t.getContent(), t.isAnonymous(), t.getCreatedAt(), author,
                topics);
    }

    private ForumPostDto toDto(ForumPost p) {
        String author = p.isAnonymous() ? "Anonymous" : displayNameFor(p.getAuthorUsername());
        return new ForumPostDto(p.getId(), p.getThreadId(), p.getContent(), p.isAnonymous(), p.getCreatedAt(), author);
    }

    @GetMapping("/threads")
    public Page<ForumThreadDto> listThreads(
            @org.springframework.web.bind.annotation.RequestParam(name = "topic", required = false) String topic,
            Pageable pageable) {
        Page<ForumThread> page = forum.listApprovedThreads(topic, pageable);
        List<ForumThreadDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    // Mine: approved content authored by the current user
    @GetMapping("/threads/mine")
    public Page<ForumThreadDto> myThreads(Authentication auth,
            @RequestParam(name = "days", required = false) Integer days,
            @RequestParam(name = "topic", required = false) String topic,
            @RequestParam(name = "sort", required = false, defaultValue = "newest") String sort,
            Pageable pageable) {
        java.time.Instant after = null;
        if (days != null && days > 0) {
            after = java.time.Instant.now().minus(java.time.Duration.ofDays(days));
        }
        Page<ForumThread> page;
        if ("engaged".equalsIgnoreCase(sort)) {
            page = forum.listApprovedThreadsByAuthorFilteredEngaged(auth.getName(), after, topic, pageable);
        } else {
            page = forum.listApprovedThreadsByAuthorFiltered(auth.getName(), after, topic, pageable);
        }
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

    @GetMapping("/posts/mine")
    public Page<ForumPostDto> myPosts(Authentication auth,
            @RequestParam(name = "days", required = false) Integer days,
            Pageable pageable) {
        java.time.Instant after = null;
        if (days != null && days > 0) {
            after = java.time.Instant.now().minus(java.time.Duration.ofDays(days));
        }
        Page<ForumPost> page = forum.listApprovedPostsByAuthorFiltered(auth.getName(), after, pageable);
        List<ForumPostDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    // Mine: pending content authored by the current user (for inline edit/delete)
    @GetMapping("/threads/mine/pending")
    public Page<ForumThreadDto> myPendingThreads(Authentication auth, Pageable pageable) {
        Page<ForumThread> page = forum.listPendingThreads(auth.getName(), pageable);
        List<ForumThreadDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    @GetMapping("/posts/mine/pending")
    public Page<ForumPostDto> myPendingPosts(Authentication auth, Pageable pageable) {
        Page<ForumPost> page = forum.listPendingPosts(auth.getName(), pageable);
        List<ForumPostDto> dto = page.stream().map(this::toDto).toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }

    public static record MyStats(long threadsApproved, long threadsPending, long postsApproved, long postsPending,
            int currentStreakDays) {
    }

    @GetMapping("/me/stats")
    public ResponseEntity<MyStats> myStats(Authentication auth) {
        String u = auth.getName();
        long ta = forum.countMyApprovedThreads(u);
        long tp = forum.countMyPendingThreads(u);
        long pa = forum.countMyApprovedPosts(u);
        long pp = forum.countMyPendingPosts(u);
        int streak = forum.computeCurrentStreakDays(u);
        return ResponseEntity.ok(new MyStats(ta, tp, pa, pp, streak));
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
        ForumThread t = forum.createThread(req.title(), req.content(), auth.getName(), req.anonymous(), req.topics());
        return ResponseEntity.status(HttpStatus.CREATED).body(t);
    }

    @PostMapping("/threads/{threadId}/posts")
    public ResponseEntity<ForumPost> reply(@PathVariable String threadId, @RequestBody ReplyRequest req,
            Authentication auth) {
        ForumPost p = forum.reply(threadId, req.content(), auth.getName(), req.anonymous());
        return ResponseEntity.status(HttpStatus.CREATED).body(p);
    }

    @PutMapping("/threads/{id}")
    public ResponseEntity<ForumThreadDto> editThread(@PathVariable String id, @RequestBody EditThreadRequest req,
            Authentication auth) {
        ForumThread t = forum.editOwnThread(id, req.title(), req.content(), req.topics(), auth.getName());
        return ResponseEntity.ok(toDto(t));
    }

    @DeleteMapping("/threads/{id}")
    public ResponseEntity<Void> deleteThread(@PathVariable String id, Authentication auth) {
        forum.deleteOwnThread(id, auth.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/posts/{id}")
    public ResponseEntity<ForumPostDto> editPost(@PathVariable String id, @RequestBody EditPostRequest req,
            Authentication auth) {
        ForumPost p = forum.editOwnPost(id, req.content(), auth.getName());
        return ResponseEntity.ok(toDto(p));
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable String id, Authentication auth) {
        forum.deleteOwnPost(id, auth.getName());
        return ResponseEntity.noContent().build();
    }

    // Report content for review: move back to PENDING
    public static record ReportRequest(String reason) {
    }

    @PostMapping("/threads/{id}/report")
    public ResponseEntity<Void> reportThread(@PathVariable String id,
            @RequestBody(required = false) ReportRequest req) {
        forum.moderateThread(id, ForumThread.ModerationStatus.PENDING);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/posts/{id}/report")
    public ResponseEntity<Void> reportPost(@PathVariable String id, @RequestBody(required = false) ReportRequest req) {
        forum.moderatePost(id, ForumPost.ModerationStatus.PENDING);
        return ResponseEntity.noContent().build();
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

    // Topic suggestions (public)
    @GetMapping("/topics/suggest")
    public ResponseEntity<java.util.List<String>> suggestTopics(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "limit", required = false, defaultValue = "10") int limit) {
        return ResponseEntity.ok(forum.suggestTopics(q, limit));
    }

    // Bookmarks (authenticated)
    @PostMapping("/threads/{id}/bookmark")
    public ResponseEntity<Void> bookmark(@PathVariable("id") String threadId, Authentication auth) {
        forum.bookmarkThread(threadId, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/threads/{id}/bookmark")
    public ResponseEntity<Void> unbookmark(@PathVariable("id") String threadId, Authentication auth) {
        forum.unbookmarkThread(threadId, auth.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/bookmarks")
    public Page<BookmarkDto> myBookmarks(Authentication auth, Pageable pageable) {
        Page<com.mcmxciillan.axon.model.ForumBookmark> page = forum.listMyBookmarks(auth.getName(), pageable);
        java.util.List<BookmarkDto> dto = page.getContent().stream()
                .map(b -> new BookmarkDto(b.getId(), b.getThreadId(), b.getCreatedAt()))
                .toList();
        return new PageImpl<>(dto, page.getPageable(), page.getTotalElements());
    }
}
