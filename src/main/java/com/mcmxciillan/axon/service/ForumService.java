package com.mcmxciillan.axon.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.ForumPost;
import com.mcmxciillan.axon.model.ForumThread;
import com.mcmxciillan.axon.repository.ForumPostRepository;
import com.mcmxciillan.axon.repository.ForumThreadRepository;

@Service
public class ForumService {
    private final ForumThreadRepository threads;
    private final ForumPostRepository posts;

    public ForumService(ForumThreadRepository threads, ForumPostRepository posts) {
        this.threads = threads;
        this.posts = posts;
    }

    public Page<ForumThread> listApprovedThreads(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return threads.findByStatusOrderByCreatedAtDesc(ForumThread.ModerationStatus.APPROVED, pageable);
        }
        return threads.findByStatus(ForumThread.ModerationStatus.APPROVED, pageable);
    }

    public Page<ForumPost> listApprovedPosts(String threadId, Pageable pageable) {
        return posts.findByThreadIdAndStatusOrderByCreatedAtAsc(threadId, ForumPost.ModerationStatus.APPROVED,
                pageable);
    }

    public java.util.Optional<ForumThread> getApprovedThread(String id) {
        return threads.findByIdAndStatus(id, ForumThread.ModerationStatus.APPROVED);
    }

    public Page<ForumPost> listAllPosts(String threadId, Pageable pageable) {
        return posts.findByThreadIdOrderByCreatedAtAsc(threadId, pageable);
    }

    public Page<ForumThread> listPendingThreads(Pageable pageable) {
        // Default asc by createdAt for stable moderation queue
        if (pageable.getSort().isUnsorted()) {
            return threads.findByStatusOrderByCreatedAtAsc(ForumThread.ModerationStatus.PENDING, pageable);
        }
        return threads.findByStatus(ForumThread.ModerationStatus.PENDING, pageable);
    }

    public Page<ForumPost> listPendingPosts(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return posts.findByStatusOrderByCreatedAtAsc(ForumPost.ModerationStatus.PENDING, pageable);
        }
        return posts.findByStatus(ForumPost.ModerationStatus.PENDING, pageable);
    }

    public Page<ForumThread> listPendingThreads(String authorUsername, Pageable pageable) {
        if (authorUsername != null && !authorUsername.isBlank()) {
            return threads.findByStatusAndAuthorUsername(ForumThread.ModerationStatus.PENDING, authorUsername,
                    pageable);
        }
        return listPendingThreads(pageable);
    }

    public Page<ForumPost> listPendingPosts(String authorUsername, Pageable pageable) {
        if (authorUsername != null && !authorUsername.isBlank()) {
            return posts.findByStatusAndAuthorUsername(ForumPost.ModerationStatus.PENDING, authorUsername, pageable);
        }
        return listPendingPosts(pageable);
    }

    @Transactional
    public ForumThread createThread(String title, String content, String author, boolean anonymous) {
        String clean = PiiStripper.strip(content);
        ForumThread t = new ForumThread(UUID.randomUUID().toString(), title, clean, author, anonymous,
                ForumThread.ModerationStatus.PENDING);
        return threads.save(t);
    }

    @Transactional
    public ForumPost reply(String threadId, String content, String author, boolean anonymous) {
        String clean = PiiStripper.strip(content);
        ForumPost p = new ForumPost(UUID.randomUUID().toString(), threadId, clean, author, anonymous,
                ForumPost.ModerationStatus.PENDING);
        return posts.save(p);
    }

    @Transactional
    public void moderateThread(String id, ForumThread.ModerationStatus status) {
        ForumThread t = threads.findById(id).orElseThrow();
        t.setStatus(status);
        threads.save(t);
    }

    @Transactional
    public void moderatePost(String id, ForumPost.ModerationStatus status) {
        ForumPost p = posts.findById(id).orElseThrow();
        p.setStatus(status);
        posts.save(p);
    }

    static class PiiStripper {
        private PiiStripper() {
        }

        // Minimal naive stripping for emails, phone numbers, URLs, and simplistic
        // name-like tokens.
        private static final String EMAIL = "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}";
        private static final String PHONE = "(?:\\+?1[ .-]?)?(?:\\(\\d{3}\\)|\\d{3})[ .-]?\\d{3}[ .-]?\\d{4}";
        private static final String URL = "(?i)(?:(?:https?|ftp)://|www\\.)[\\w.-]+(?:/[\\w./?%&=#-]*)?";
        private static final String SSN = "\\b(?!000|666|9)\\d{3}[- ]?\\d{2}[- ]?\\d{4}\\b";
        // very rough: First Last with capitalized tokens (avoid over-stripping common
        // words)
        private static final String NAME_LIKE = "\\b([A-Z][a-z]{2,}\\s+[A-Z][a-z]{2,})\\b";

        public static String strip(String s) {
            if (s == null)
                return null;
            String r = s;
            r = r.replaceAll(EMAIL, "[redacted-email]");
            r = r.replaceAll(PHONE, "[redacted-phone]");
            r = r.replaceAll(URL, "[redacted-url]");
            r = r.replaceAll(NAME_LIKE, "[redacted-name]");
            r = r.replaceAll(SSN, "[redacted-ssn]");
            // collapse extra whitespace left by redactions
            r = r.replaceAll("\\s{2,}", " ").trim();
            return r;
        }
    }
}
