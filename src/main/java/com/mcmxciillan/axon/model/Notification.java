package com.mcmxciillan.axon.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
    @Id
    private String id;
    private String username; // recipient
    private String caseId; // related case
    private String objectType; // e.g., CASE_NOTE
    private String objectId; // e.g., note id
    private String message;
    private Instant createdAt;
    private Instant readAt; // null when unread

    public static Notification mention(String username, String caseId, String noteId, String author, String preview) {
        Notification n = new Notification();
        n.id = UUID.randomUUID().toString();
        n.username = username;
        n.caseId = caseId;
        n.objectType = "CASE_NOTE";
        n.objectId = noteId;
        n.message = String.format("%s mentioned you: %s", author, preview);
        n.createdAt = Instant.now();
        n.readAt = null;
        return n;
    }
}
