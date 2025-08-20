package com.mcmxciillan.axon.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.mcmxciillan.axon.model.CaseTask;
import com.mcmxciillan.axon.model.CaseTaskStatus;
import com.mcmxciillan.axon.service.CaseTaskService;
import com.mcmxciillan.axon.service.ConsentService;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cases/{id}/tasks")
@RequiredArgsConstructor
public class CaseTaskController {

    private final CaseTaskService service;
    private final ConsentService consentService;

    @GetMapping
    public ResponseEntity<Object> list(@PathVariable String id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!consentService.isConsentSatisfiedForUser(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            Page<CaseTask> tasks = service.list(id, auth.getName(), page, size);
            return ResponseEntity.ok(tasks);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping
    public ResponseEntity<Object> add(@PathVariable String id, @RequestBody AddTaskRequest req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!consentService.isConsentSatisfiedForUser(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            CaseTask t = service.add(id, auth.getName(), req.getTitle(), req.getAssignee(), req.getDueAt());
            return ResponseEntity.status(HttpStatus.CREATED).body(t);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping("/{taskId}/status")
    public ResponseEntity<Object> setStatus(@PathVariable String id, @PathVariable String taskId,
            @RequestBody SetStatusRequest req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!consentService.isConsentSatisfiedForUser(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            CaseTask t = service.updateStatus(id, auth.getName(), taskId, req.getStatus());
            return ResponseEntity.ok(t);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Object> delete(@PathVariable String id, @PathVariable String taskId, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (!consentService.isConsentSatisfiedForUser(id, auth.getName()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            service.delete(id, auth.getName(), taskId);
            return ResponseEntity.noContent().build();
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @Data
    public static class AddTaskRequest {
        private String title;
        private String assignee;
        private java.time.Instant dueAt;
    }

    @Data
    public static class SetStatusRequest {
        private CaseTaskStatus status;
    }
}
