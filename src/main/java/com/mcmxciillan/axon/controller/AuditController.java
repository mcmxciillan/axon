package com.mcmxciillan.axon.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.Instant;

import com.mcmxciillan.axon.model.AuditEvent;
import com.mcmxciillan.axon.service.AuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mcmxciillan.axon.service.CaseService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cases/{id}/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService audit;
    private final CaseService caseService;
    private final ObjectMapper objectMapper;

    @GetMapping
    public ResponseEntity<Page<AuditEvent>> list(@PathVariable("id") String caseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Instant since,
            @RequestParam(required = false) Instant until,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(401).build();
        if (!caseService.canAccess(caseId, auth.getName()))
            return ResponseEntity.status(403).build();
        if (actor != null || action != null || since != null || until != null) {
            return ResponseEntity.ok(audit.listFiltered("CASE", caseId,
                    com.mcmxciillan.axon.service.AuditFilter.of(actor, action, since, until), page, size));
        }
        return ResponseEntity.ok(audit.list("CASE", caseId, page, size));
    }

    @GetMapping(value = "/export", produces = MediaType.APPLICATION_NDJSON_VALUE)
    public ResponseEntity<String> exportAll(@PathVariable("id") String caseId, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(401).build();
        if (!caseService.canAccess(caseId, auth.getName()))
            return ResponseEntity.status(403).build();
        try {
            var events = audit.listAll("CASE", caseId);
            StringBuilder sb = new StringBuilder();
            for (AuditEvent e : events) {
                sb.append(objectMapper.writeValueAsString(e)).append('\n');
            }
            HttpHeaders h = new HttpHeaders();
            h.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=case-" + caseId + "-audit.ndjson");
            return ResponseEntity.ok().headers(h).contentType(MediaType.APPLICATION_NDJSON).body(sb.toString());
        } catch (Exception _) {
            return ResponseEntity.status(500).build();
        }
    }
}
