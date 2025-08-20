package com.mcmxciillan.axon.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "case_notes", indexes = @Index(name = "idx_case_notes_case", columnList = "caseId"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CaseNote {
    @Id
    private String id; // UUID string

    @Column(nullable = false)
    private String caseId;

    @Column(nullable = false)
    private String author; // username

    @Column(nullable = false, length = 8000)
    private String content;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public static CaseNote newNote(String caseId, String author, String content) {
        CaseNote n = new CaseNote();
        n.id = UUID.randomUUID().toString();
        n.caseId = caseId;
        n.author = author;
        n.content = content;
        n.createdAt = Instant.now();
        return n;
    }
}
