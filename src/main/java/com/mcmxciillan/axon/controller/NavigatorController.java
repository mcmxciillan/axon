package com.mcmxciillan.axon.controller;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.NavigatorEntry;
import com.mcmxciillan.axon.service.NavigatorService;
import com.mcmxciillan.axon.service.AccountService;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/navigator")
@RequiredArgsConstructor
public class NavigatorController {
    private final NavigatorService service;
    private final AccountService accounts;

    @GetMapping
    public List<NavigatorEntry> list(String state, String insurer) {
        return service.listApproved(state, insurer);
    }

    @GetMapping("/page")
    public Page<NavigatorEntry> listPage(String state, String insurer, Integer page, Integer size) {
        int p = page == null ? 0 : page;
        int s = size == null ? 25 : size;
        return service.listApprovedPage(state, insurer, p, s);
    }

    @PreAuthorize("hasAnyRole('CLINICIAN','MODERATOR','USER')")
    @PostMapping
    public ResponseEntity<Object> submit(@RequestBody SubmitReq req, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        if (req == null || req.getInsurer() == null || req.getInsurer().isBlank() || req.getState() == null
                || req.getState().isBlank()) {
            return ResponseEntity.badRequest().body("missing required fields");
        }
        // Only verified users may submit
        var uOpt = accounts.findByEmail(auth.getName());
        if (uOpt.isEmpty() || !uOpt.get().isVerified()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("verification required");
        }
        NavigatorEntry e = service.submit(auth.getName(), req.getInsurer(), req.getPlan(), req.getState(),
                req.getPhone(), req.getUrl(), req.getNotes());
        return ResponseEntity.created(URI.create("/navigator/" + e.getId()))
                .body(Map.of("id", e.getId(), "status", e.getStatus()));
    }

    @PreAuthorize("hasRole('MODERATOR')")
    @GetMapping("/pending")
    public List<NavigatorEntry> pending(String state) {
        return service.listPending(state);
    }

    @PreAuthorize("hasRole('MODERATOR')")
    @GetMapping("/pending/page")
    public Page<NavigatorEntry> pendingPage(String state, Integer page, Integer size) {
        int p = page == null ? 0 : page;
        int s = size == null ? 25 : size;
        return service.listPendingPage(state, p, s);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/mine")
    public List<NavigatorEntry> mine(String state, Authentication auth) {
        return service.listMine(auth.getName(), state);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/mine/page")
    public Page<NavigatorEntry> minePage(String state, Integer page, Integer size, Authentication auth) {
        int p = page == null ? 0 : page;
        int s = size == null ? 25 : size;
        return service.listMinePage(auth.getName(), state, p, s);
    }

    @PreAuthorize("hasRole('MODERATOR')")
    @PostMapping("/{id}/approve")
    public NavigatorEntry approve(@PathVariable String id, Authentication auth) {
        return service.decide(id, auth == null ? "" : auth.getName(), true);
    }

    @PreAuthorize("hasRole('MODERATOR')")
    @PostMapping("/{id}/reject")
    public NavigatorEntry reject(@PathVariable String id, Authentication auth) {
        return service.decide(id, auth == null ? "" : auth.getName(), false);
    }

    @Data
    public static class SubmitReq {
        private String insurer;
        private String plan;
        private String state;
        private String phone;
        private String url;
        private String notes;
    }
}
