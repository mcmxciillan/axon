package com.mcmxciillan.axon.model;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Index;

@Entity
@Table(name = "forum_posts", indexes = {
        @Index(name = "idx_post_thread_status", columnList = "threadId,status"),
        @Index(name = "idx_post_author_created", columnList = "authorUsername,createdAt")
})
public class ForumPost {

    public enum ModerationStatus {
        PENDING, APPROVED, REJECTED
    }

    @Id
    private String id; // UUID

    @Column(nullable = false)
    private String threadId;

    @Column(nullable = false, length = 8000)
    private String content;

    @Column(nullable = false)
    private String authorUsername;

    @Column(nullable = false)
    private boolean anonymous;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModerationStatus status = ModerationStatus.PENDING;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public ForumPost() {
    }

    public ForumPost(String id, String threadId, String content, String authorUsername, boolean anonymous,
            ModerationStatus status) {
        this.id = id;
        this.threadId = threadId;
        this.content = content;
        this.authorUsername = authorUsername;
        this.anonymous = anonymous;
        this.status = status;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getThreadId() {
        return threadId;
    }

    public void setThreadId(String threadId) {
        this.threadId = threadId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public void setAuthorUsername(String authorUsername) {
        this.authorUsername = authorUsername;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public ModerationStatus getStatus() {
        return status;
    }

    public void setStatus(ModerationStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
