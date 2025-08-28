package com.mcmxciillan.axon.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.ForumPost;
import com.mcmxciillan.axon.model.ForumThread;
import com.mcmxciillan.axon.repository.ForumPostRepository;
import com.mcmxciillan.axon.repository.ForumBookmarkRepository;
import com.mcmxciillan.axon.model.ForumBookmark;
import com.mcmxciillan.axon.repository.ForumThreadRepository;

@Service
public class ForumService {
    private static final String SORT_CREATED_AT = "createdAt";
    private final ForumThreadRepository threads;
    private final ForumPostRepository posts;
    private final ForumBookmarkRepository bookmarks;

    public ForumService(ForumThreadRepository threads, ForumPostRepository posts, ForumBookmarkRepository bookmarks) {
        this.threads = threads;
        this.posts = posts;
        this.bookmarks = bookmarks;
    }

    public Page<ForumThread> listApprovedThreads(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return threads.findByStatusOrderByCreatedAtDesc(ForumThread.ModerationStatus.APPROVED, pageable);
        }
        return threads.findByStatus(ForumThread.ModerationStatus.APPROVED, pageable);
    }

    public Page<ForumThread> listApprovedThreads(String topic, Pageable pageable) {
        String t = topic == null ? null : topic.trim();
        if (t == null || t.isBlank()) {
            return listApprovedThreads(pageable);
        }
        if (pageable.getSort().isUnsorted()) {
            // Prefer stable default ordering when not specified
            org.springframework.data.domain.Pageable ordered = org.springframework.data.domain.PageRequest.of(
                    pageable.getPageNumber(), pageable.getPageSize(),
                    org.springframework.data.domain.Sort.by(SORT_CREATED_AT).descending());
            return threads.findByStatusAndTopicsCsvContainingIgnoreCase(ForumThread.ModerationStatus.APPROVED, t,
                    ordered);
        }
        return threads.findByStatusAndTopicsCsvContainingIgnoreCase(ForumThread.ModerationStatus.APPROVED, t,
                pageable);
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

    // "My Activity" helpers
    public Page<ForumThread> listApprovedThreadsByAuthor(String authorUsername, Pageable pageable) {
        if (authorUsername == null || authorUsername.isBlank()) {
            return Page.empty(pageable);
        }
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                        Sort.by(SORT_CREATED_AT).descending())
                : pageable;
        return threads.findByStatusAndAuthorUsername(ForumThread.ModerationStatus.APPROVED, authorUsername, effective);
    }

    public Page<ForumPost> listApprovedPostsByAuthor(String authorUsername, Pageable pageable) {
        if (authorUsername == null || authorUsername.isBlank()) {
            return Page.empty(pageable);
        }
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                        Sort.by(SORT_CREATED_AT).descending())
                : pageable;
        return posts.findByStatusAndAuthorUsername(ForumPost.ModerationStatus.APPROVED, authorUsername, effective);
    }

    public Page<ForumThread> listApprovedThreadsByAuthorFiltered(String authorUsername, java.time.Instant after,
            String topic, Pageable pageable) {
        if (authorUsername == null || authorUsername.isBlank()) {
            return Page.empty(pageable);
        }
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                        Sort.by(SORT_CREATED_AT).descending())
                : pageable;
        boolean hasAfter = after != null;
        boolean hasTopic = topic != null && !topic.isBlank();
        if (hasAfter && hasTopic) {
            return threads.findByStatusAndAuthorUsernameAndCreatedAtAfterAndTopicsCsvContainingIgnoreCase(
                    ForumThread.ModerationStatus.APPROVED, authorUsername, after, topic, effective);
        } else if (hasAfter) {
            return threads.findByStatusAndAuthorUsernameAndCreatedAtAfter(
                    ForumThread.ModerationStatus.APPROVED, authorUsername, after, effective);
        } else if (hasTopic) {
            return threads.findByStatusAndAuthorUsernameAndTopicsCsvContainingIgnoreCase(
                    ForumThread.ModerationStatus.APPROVED, authorUsername, topic, effective);
        } else {
            return threads.findByStatusAndAuthorUsername(ForumThread.ModerationStatus.APPROVED, authorUsername,
                    effective);
        }
    }

    public Page<ForumPost> listApprovedPostsByAuthorFiltered(String authorUsername, java.time.Instant after,
            Pageable pageable) {
        if (authorUsername == null || authorUsername.isBlank()) {
            return Page.empty(pageable);
        }
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                        Sort.by(SORT_CREATED_AT).descending())
                : pageable;
        if (after != null) {
            return posts.findByStatusAndAuthorUsernameAndCreatedAtAfter(ForumPost.ModerationStatus.APPROVED,
                    authorUsername, after, effective);
        }
        return posts.findByStatusAndAuthorUsername(ForumPost.ModerationStatus.APPROVED, authorUsername, effective);
    }

    // Engagement sort: order user's approved threads by reply count (approved
    // posts) desc, then createdAt desc.
    public Page<ForumThread> listApprovedThreadsByAuthorFilteredEngaged(String authorUsername,
            java.time.Instant after, String topic, Pageable pageable) {
        if (authorUsername == null || authorUsername.isBlank()) {
            return Page.empty(pageable);
        }
        return threads.findMyApprovedThreadsOrderByEngagement(
                authorUsername,
                ForumThread.ModerationStatus.APPROVED,
                ForumPost.ModerationStatus.APPROVED,
                after,
                (topic == null || topic.isBlank()) ? null : topic,
                pageable);
    }

    public long countMyApprovedThreads(String authorUsername) {
        if (authorUsername == null || authorUsername.isBlank())
            return 0L;
        return threads.countByAuthorUsernameAndStatus(authorUsername, ForumThread.ModerationStatus.APPROVED);
    }

    public long countMyPendingThreads(String authorUsername) {
        if (authorUsername == null || authorUsername.isBlank())
            return 0L;
        return threads.countByAuthorUsernameAndStatus(authorUsername, ForumThread.ModerationStatus.PENDING);
    }

    public long countMyApprovedPosts(String authorUsername) {
        if (authorUsername == null || authorUsername.isBlank())
            return 0L;
        return posts.countByAuthorUsernameAndStatus(authorUsername, ForumPost.ModerationStatus.APPROVED);
    }

    public long countMyPendingPosts(String authorUsername) {
        if (authorUsername == null || authorUsername.isBlank())
            return 0L;
        return posts.countByAuthorUsernameAndStatus(authorUsername, ForumPost.ModerationStatus.PENDING);
    }

    // Simple daily activity streak across approved threads and posts.
    public int computeCurrentStreakDays(String authorUsername) {
        if (authorUsername == null || authorUsername.isBlank())
            return 0;
        java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneOffset.UTC);
        java.util.Set<java.time.LocalDate> days = new java.util.HashSet<>();
        for (ForumThread t : threads.findTop365ByAuthorUsernameAndStatusOrderByCreatedAtDesc(authorUsername,
                ForumThread.ModerationStatus.APPROVED)) {
            if (t.getCreatedAt() != null) {
                days.add(t.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate());
            }
        }
        for (ForumPost p : posts.findTop200ByAuthorUsernameOrderByCreatedAtDesc(authorUsername)) {
            if (p.getStatus() == ForumPost.ModerationStatus.APPROVED && p.getCreatedAt() != null) {
                days.add(p.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate());
            }
        }
        int streak = 0;
        java.time.LocalDate d = today;
        while (days.contains(d)) {
            streak++;
            d = d.minusDays(1);
        }
        return streak;
    }

    @Transactional
    public ForumThread createThread(String title, String content, String author, boolean anonymous, String topicsCsv) {
        String clean = PiiStripper.strip(content);
        String topics = normalizeTopics(topicsCsv);
        ForumThread t = new ForumThread(UUID.randomUUID().toString(), title, clean, author, anonymous,
                topics, ForumThread.ModerationStatus.APPROVED);
        return threads.save(t);
    }

    @Transactional
    public ForumPost reply(String threadId, String content, String author, boolean anonymous) {
        String clean = PiiStripper.strip(content);
        ForumPost p = new ForumPost(UUID.randomUUID().toString(), threadId, clean, author, anonymous,
                ForumPost.ModerationStatus.APPROVED);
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

    // Ownership operations (allow while PENDING for safety)
    @Transactional
    public ForumPost editOwnPost(String id, String newContent, String username) {
        ForumPost p = posts.findById(id).orElseThrow();
        if (username == null || !username.equalsIgnoreCase(p.getAuthorUsername())) {
            throw new org.springframework.security.access.AccessDeniedException("not owner");
        }
        if (p.getStatus() != ForumPost.ModerationStatus.PENDING) {
            throw new IllegalStateException("cannot edit after moderation");
        }
        p.setContent(PiiStripper.strip(newContent));
        return posts.save(p);
    }

    @Transactional
    public void deleteOwnPost(String id, String username) {
        ForumPost p = posts.findById(id).orElseThrow();
        if (username == null || !username.equalsIgnoreCase(p.getAuthorUsername())) {
            throw new org.springframework.security.access.AccessDeniedException("not owner");
        }
        if (p.getStatus() != ForumPost.ModerationStatus.PENDING) {
            throw new IllegalStateException("cannot delete after moderation");
        }
        posts.deleteById(id);
    }

    @Transactional
    public ForumThread editOwnThread(String id, String title, String content, String topicsCsv, String username) {
        ForumThread t = threads.findById(id).orElseThrow();
        if (username == null || !username.equalsIgnoreCase(t.getAuthorUsername())) {
            throw new org.springframework.security.access.AccessDeniedException("not owner");
        }
        if (t.getStatus() != ForumThread.ModerationStatus.PENDING) {
            throw new IllegalStateException("cannot edit after moderation");
        }
        if (title != null && !title.isBlank())
            t.setTitle(title.trim());
        if (content != null && !content.isBlank())
            t.setContent(PiiStripper.strip(content));
        if (topicsCsv != null)
            t.setTopicsCsv(normalizeTopics(topicsCsv));
        t.setUpdatedAt(java.time.Instant.now());
        return threads.save(t);
    }

    @Transactional
    public void deleteOwnThread(String id, String username) {
        ForumThread t = threads.findById(id).orElseThrow();
        if (username == null || !username.equalsIgnoreCase(t.getAuthorUsername())) {
            throw new org.springframework.security.access.AccessDeniedException("not owner");
        }
        if (t.getStatus() != ForumThread.ModerationStatus.PENDING) {
            throw new IllegalStateException("cannot delete after moderation");
        }
        threads.deleteById(id);
    }

    // Bookmarks
    @Transactional
    public ForumBookmark bookmarkThread(String threadId, String username) {
        if (username == null || username.isBlank())
            throw new IllegalArgumentException("username required");
        if (threadId == null || threadId.isBlank())
            throw new IllegalArgumentException("threadId required");
        if (bookmarks.existsByUsernameAndThreadId(username, threadId)) {
            // idempotent
            return null;
        }
        ForumBookmark bm = new ForumBookmark(UUID.randomUUID().toString(), username, threadId);
        return bookmarks.save(bm);
    }

    @Transactional
    public void unbookmarkThread(String threadId, String username) {
        if (username == null || username.isBlank())
            return;
        if (threadId == null || threadId.isBlank())
            return;
        bookmarks.deleteByUsernameAndThreadId(username, threadId);
    }

    public Page<ForumBookmark> listMyBookmarks(String username, Pageable pageable) {
        if (username == null || username.isBlank())
            return Page.empty(pageable);
        return bookmarks.findByUsernameOrderByCreatedAtDesc(username, pageable);
    }

    static class PiiStripper {
        private PiiStripper() {
        }

        // Minimal naive stripping for emails, phone numbers, URLs, SSN, and simplistic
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

    private static String normalizeTopics(String topicsCsv) {
        if (topicsCsv == null || topicsCsv.isBlank())
            return "";
        return java.util.Arrays.stream(topicsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.length() > 40 ? s.substring(0, 40) : s)
                .distinct()
                .limit(10)
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }

    /**
     * Suggest popular topics based on recently approved threads. Filters by
     * optional
     * prefix (case-insensitive) and returns up to {@code limit} suggestions,
     * ordered by frequency desc then alphabetically.
     */
    public java.util.List<String> suggestTopics(String query, int limit) {
        int lim = limit <= 0 ? 10 : Math.min(limit, 20);
        String q = query == null ? "" : query.trim().toLowerCase();
        Page<ForumThread> page = listApprovedThreads(PageRequest.of(0, 1000, Sort.by(SORT_CREATED_AT).descending()));
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        for (ForumThread t : page.getContent()) {
            accumulateTopicCounts(counts, t.getTopicsCsv(), q);
        }
        return counts.entrySet().stream()
                .sorted(java.util.Map.Entry.<String, Integer>comparingByValue(java.util.Comparator.reverseOrder())
                        .thenComparing(java.util.Map.Entry::getKey))
                .limit(lim)
                .map(java.util.Map.Entry::getKey)
                .toList();
    }

    private static void accumulateTopicCounts(java.util.Map<String, Integer> counts, String csv, String qLower) {
        if (csv == null || csv.isBlank())
            return;
        for (String raw : csv.split(",")) {
            String topic = raw == null ? "" : raw.trim();
            if (!topic.isEmpty() && (qLower.isEmpty() || topic.toLowerCase().startsWith(qLower))) {
                counts.merge(topic, 1, Integer::sum);
            }
        }
    }
}
