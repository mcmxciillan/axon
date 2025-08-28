package com.mcmxciillan.axon.model;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Index;

@Entity
@Table(name = "forum_bookmarks", indexes = {
        @Index(name = "idx_bm_user_created", columnList = "username,createdAt"),
        @Index(name = "idx_bm_user_thread", columnList = "username,threadId", unique = true)
})
public class ForumBookmark {
    @Id
    private String id; // UUID

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String threadId;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public ForumBookmark() {
    }

    public ForumBookmark(String id, String username, String threadId) {
        this.id = id;
        this.username = username;
        this.threadId = threadId;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getThreadId() {
        return threadId;
    }

    public void setThreadId(String threadId) {
        this.threadId = threadId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
