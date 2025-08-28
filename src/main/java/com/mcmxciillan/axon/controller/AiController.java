package com.mcmxciillan.axon.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.mcmxciillan.axon.service.AiService;
import com.mcmxciillan.axon.service.AiFileStore;

import java.util.List;

@RestController
@RequestMapping("/ai")
@PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR')")
@ConditionalOnBean(AiService.class)
public class AiController {
    private final AiService ai;

    public AiController(AiService ai) {
        this.ai = ai;
    }

    public static record CreateSessionRequest(String clientName) {
    }

    public static record SendRequest(String content, String noteType) {
    }

    public static record RenameRequest(String clientName) {
    }

    @PostMapping("/sessions")
    public ResponseEntity<com.mcmxciillan.axon.service.AiFileStore.Session> create(
            @RequestBody CreateSessionRequest req, Authentication auth) {
        com.mcmxciillan.axon.service.AiFileStore.Session s = ai.createSession(auth.getName(), req.clientName());
        return ResponseEntity.ok(s);
    }

    @GetMapping("/sessions")
    public List<AiService.SessionInfo> list(Authentication auth) {
        return ai.listSessions(auth.getName());
    }

    @GetMapping("/sessions/{id}")
    public com.mcmxciillan.axon.service.AiFileStore.Session get(@PathVariable String id, Authentication auth) {
        return ai.getSession(auth.getName(), id);
    }

    @PostMapping("/sessions/{id}/message")
    public AiService.ChatResponse send(@PathVariable String id, @RequestBody SendRequest req, Authentication auth) {
        return ai.send(auth.getName(), id, req.content(), req.noteType());
    }

    @PutMapping("/sessions/{id}")
    public com.mcmxciillan.axon.service.AiFileStore.Session rename(@PathVariable String id,
            @RequestBody RenameRequest req, Authentication auth) {
        return ai.renameSession(auth.getName(), id, req.clientName());
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id, Authentication auth) {
        boolean deleted = ai.deleteSession(auth.getName(), id);
        return deleted ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @ExceptionHandler(AiFileStore.StorageException.class)
    public ResponseEntity<Object> handleStorage(AiFileStore.StorageException ex) {
        // Treat storage errors (e.g., missing file/session) as 404 for client
        // ergonomics
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("session not found");
    }
}
