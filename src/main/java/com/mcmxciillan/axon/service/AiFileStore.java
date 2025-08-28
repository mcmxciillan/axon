package com.mcmxciillan.axon.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Minimal per-user AI chat storage using JSON files under build/storage/ai.
 * Stores a persistent context block at the top of the file. When trimming
 * history,
 * the service should summarize messages and update the context.
 */
public class AiFileStore {
    public static record Message(String role, String content, Instant createdAt) {
    }

    public static record Context(String generalSummary, List<String> potentialSymptoms, List<String> potentialNextSteps,
            Instant updatedAt) {
    }

    public static record Session(String id, String clientName, String owner, Instant createdAt, Instant updatedAt,
            Context context, List<Message> messages) {
    }

    private final Path root;
    private final ObjectMapper om;

    public AiFileStore(Path root) {
        this.root = root;
        this.om = new ObjectMapper()
                .setSerializationInclusion(JsonInclude.Include.NON_NULL)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    Path userDir(String user) {
        return root.resolve(safe(user));
    }

    Path sessionFile(String user, String id) {
        return userDir(user).resolve(safe(id) + ".json");
    }

    static String safe(String s) {
        return s == null ? "" : s.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    Session create(String user, String clientName) {
        try {
            Files.createDirectories(userDir(user));
            String id = UUID.randomUUID().toString();
            Instant now = Instant.now();
            Session session = new Session(id, clientName, user, now, now, new Context("", List.of(), List.of(), now),
                    new ArrayList<>());
            write(sessionFile(user, id), session);
            return session;
        } catch (IOException e) {
            throw new StorageException("Failed to create AI session", e);
        }
    }

    Session read(String user, String id) {
        try {
            byte[] b = Files.readAllBytes(sessionFile(user, id));
            return om.readValue(b, Session.class);
        } catch (IOException e) {
            throw new StorageException("Failed to read AI session", e);
        }
    }

    void write(Path file, Session s) {
        try {
            s = new Session(s.id(), s.clientName(), s.owner(), s.createdAt(), Instant.now(), s.context(), s.messages());
            Files.writeString(file, om.writeValueAsString(s), StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Failed to write AI session", e);
        }
    }

    Session append(String user, String id, Message m) {
        Session s = read(user, id);
        s.messages().add(m);
        write(sessionFile(user, id), s);
        return s;
    }

    Session rename(String user, String id, String newClientName) {
        Session s = read(user, id);
        Session updated = new Session(s.id(), newClientName, s.owner(), s.createdAt(), Instant.now(), s.context(),
                s.messages());
        write(sessionFile(user, id), updated);
        return updated;
    }

    boolean delete(String user, String id) {
        try {
            return Files.deleteIfExists(sessionFile(user, id));
        } catch (IOException e) {
            throw new StorageException("Failed to delete AI session", e);
        }
    }

    List<Session> list(String user) {
        try {
            Path dir = userDir(user);
            if (!Files.exists(dir))
                return List.of();
            List<Session> list = new ArrayList<>();
            try (var stream = Files.list(dir)) {
                for (Path p : stream.filter(f -> f.getFileName().toString().endsWith(".json")).toList()) {
                    addIfReadable(list, p);
                }
            }
            list.sort((a, b) -> b.updatedAt().compareTo(a.updatedAt()));
            return list;
        } catch (IOException e) {
            throw new StorageException("Failed to list AI sessions", e);
        }
    }

    private void addIfReadable(List<Session> list, Path p) {
        try {
            list.add(om.readValue(Files.readAllBytes(p), Session.class));
        } catch (Exception _) {
            // ignore unreadable files
        }
    }

    public static class StorageException extends RuntimeException {
        StorageException(String msg, Throwable cause) {
            super(msg, cause);
        }
    }
}
