package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.ForumThread;

public interface ForumThreadRepository extends JpaRepository<ForumThread, String> {
    Page<ForumThread> findByStatusOrderByCreatedAtDesc(ForumThread.ModerationStatus status, Pageable pageable);

    List<ForumThread> findByAuthorUsernameOrderByCreatedAtDesc(String authorUsername);

    java.util.Optional<ForumThread> findByIdAndStatus(String id, ForumThread.ModerationStatus status);

    Page<ForumThread> findByStatusOrderByCreatedAtAsc(ForumThread.ModerationStatus status, Pageable pageable);

    // Flexible pageable to allow external Sort control (e.g., moderation UI)
    Page<ForumThread> findByStatus(ForumThread.ModerationStatus status, Pageable pageable);

    Page<ForumThread> findByStatusAndAuthorUsername(ForumThread.ModerationStatus status, String authorUsername,
            Pageable pageable);
}
