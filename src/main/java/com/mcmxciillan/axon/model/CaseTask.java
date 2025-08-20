package com.mcmxciillan.axon.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "case_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CaseTask {
    @Id
    private String id; // UUID

    @Column(nullable = false)
    private String caseId;

    @Column(nullable = false)
    private String title;

    private String assignee; // optional username

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseTaskStatus status = CaseTaskStatus.TODO;

    private Instant dueAt; // optional

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public static CaseTask newTask(String caseId, String title, String assignee, Instant dueAt) {
        CaseTask t = new CaseTask();
        t.id = UUID.randomUUID().toString();
        t.caseId = caseId;
        t.title = title;
        t.assignee = assignee;
        t.status = CaseTaskStatus.TODO;
        t.createdAt = Instant.now();
        t.dueAt = dueAt;
        return t;
    }
}
