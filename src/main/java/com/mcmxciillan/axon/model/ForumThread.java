package com.mcmxciillan.axon.model;

import java.time.Instant;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import jakarta.persistence.Index;

@Entity
@Table(name = "forum_threads", indexes = {
        @Index(name = "idx_thread_status_created", columnList = "status,createdAt"),
        @Index(name = "idx_thread_author_status_created", columnList = "authorUsername,status,createdAt"),
        @Index(name = "idx_thread_topics", columnList = "topicsCsv")
})
public class ForumThread {

    public enum ModerationStatus {
        PENDING, APPROVED, REJECTED
    }

    @Id
    private String id; // UUID string

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 8000)
    private String content;

    @Column(nullable = false)
    private String authorUsername; // original author; not shown if anonymous

    @Column(nullable = false)
    private boolean anonymous;

    // Comma-separated list of topics/tags (e.g., "burnout,billing issue,cbt")
    @Column(nullable = false, length = 512)
    private String topicsCsv = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModerationStatus status = ModerationStatus.PENDING;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public ForumThread() {
    }

    public ForumThread(String id, String title, String content, String authorUsername, boolean anonymous,
            ModerationStatus status) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.authorUsername = authorUsername;
        this.anonymous = anonymous;
        this.status = status;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public ForumThread(String id, String title, String content, String authorUsername, boolean anonymous,
            String topicsCsv, ModerationStatus status) {
        this(id, title, content, authorUsername, anonymous, status);
        this.topicsCsv = topicsCsv == null ? "" : topicsCsv;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getTopicsCsv() {
        return topicsCsv;
    }

    public void setTopicsCsv(String topicsCsv) {
        this.topicsCsv = topicsCsv == null ? "" : topicsCsv;
    }
}
