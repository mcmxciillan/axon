package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.mcmxciillan.axon.model.ForumThread;
import com.mcmxciillan.axon.model.ForumPost;

public interface ForumThreadRepository extends JpaRepository<ForumThread, String> {
    Page<ForumThread> findByStatusOrderByCreatedAtDesc(ForumThread.ModerationStatus status, Pageable pageable);

    List<ForumThread> findByAuthorUsernameOrderByCreatedAtDesc(String authorUsername);

    java.util.Optional<ForumThread> findByIdAndStatus(String id, ForumThread.ModerationStatus status);

    Page<ForumThread> findByStatusOrderByCreatedAtAsc(ForumThread.ModerationStatus status, Pageable pageable);

    // Flexible pageable to allow external Sort control (e.g., moderation UI)
    Page<ForumThread> findByStatus(ForumThread.ModerationStatus status, Pageable pageable);

    Page<ForumThread> findByStatusAndAuthorUsername(ForumThread.ModerationStatus status, String authorUsername,
            Pageable pageable);

    Page<ForumThread> findByStatusAndTopicsCsvContainingIgnoreCase(ForumThread.ModerationStatus status, String topic,
            Pageable pageable);

    long countByAuthorUsernameAndStatus(String authorUsername, ForumThread.ModerationStatus status);

    Page<ForumThread> findByStatusAndAuthorUsernameAndCreatedAtAfter(
            ForumThread.ModerationStatus status,
            String authorUsername,
            java.time.Instant createdAt,
            Pageable pageable);

    Page<ForumThread> findByStatusAndAuthorUsernameAndTopicsCsvContainingIgnoreCase(
            ForumThread.ModerationStatus status,
            String authorUsername,
            String topic,
            Pageable pageable);

    Page<ForumThread> findByStatusAndAuthorUsernameAndCreatedAtAfterAndTopicsCsvContainingIgnoreCase(
            ForumThread.ModerationStatus status,
            String authorUsername,
            java.time.Instant createdAt,
            String topic,
            Pageable pageable);

    java.util.List<ForumThread> findTop200ByAuthorUsernameOrderByCreatedAtDesc(String authorUsername);

    java.util.List<ForumThread> findTop365ByAuthorUsernameAndStatusOrderByCreatedAtDesc(
            String authorUsername,
            ForumThread.ModerationStatus status);

    @Query("select t from ForumThread t left join ForumPost p on p.threadId = t.id and p.status = :pstatus " +
            "where t.status = :tstatus and t.authorUsername = :author " +
            "and (:createdAfter is null or t.createdAt > :createdAfter) " +
            "and (:topic is null or lower(t.topicsCsv) like concat('%', lower(:topic), '%')) " +
            "group by t.id order by count(p.id) desc, t.createdAt desc")
    Page<ForumThread> findMyApprovedThreadsOrderByEngagement(
            @Param("author") String author,
            @Param("tstatus") ForumThread.ModerationStatus threadStatus,
            @Param("pstatus") ForumPost.ModerationStatus postStatus,
            @Param("createdAfter") java.time.Instant createdAfter,
            @Param("topic") String topic,
            Pageable pageable);
}
