package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.ForumPost;

public interface ForumPostRepository extends JpaRepository<ForumPost, String> {
    Page<ForumPost> findByThreadIdAndStatusOrderByCreatedAtAsc(String threadId, ForumPost.ModerationStatus status,
            Pageable pageable);

    Page<ForumPost> findByThreadIdOrderByCreatedAtAsc(String threadId, Pageable pageable);

    Page<ForumPost> findByStatusOrderByCreatedAtAsc(ForumPost.ModerationStatus status, Pageable pageable);

    List<ForumPost> findByThreadIdOrderByCreatedAtAsc(String threadId);

    // Flexible pageable to allow external Sort control (e.g., moderation UI)
    Page<ForumPost> findByStatus(ForumPost.ModerationStatus status, Pageable pageable);

    Page<ForumPost> findByStatusAndAuthorUsername(ForumPost.ModerationStatus status, String authorUsername,
            Pageable pageable);

    long countByAuthorUsernameAndStatus(String authorUsername, ForumPost.ModerationStatus status);

    Page<ForumPost> findByStatusAndAuthorUsernameAndCreatedAtAfter(
            ForumPost.ModerationStatus status,
            String authorUsername,
            java.time.Instant createdAt,
            Pageable pageable);

    java.util.List<ForumPost> findTop200ByAuthorUsernameOrderByCreatedAtDesc(String authorUsername);
}
