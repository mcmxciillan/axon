package com.mcmxciillan.axon.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.BreakGlassGrant;
import com.mcmxciillan.axon.service.BreakGlassService;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cases/{id}/break-glass")
@RequiredArgsConstructor
public class BreakGlassController {

    private final BreakGlassService breakGlass;

    @PostMapping
    public ResponseEntity<Object> grant(@PathVariable("id") String caseId, @RequestBody GrantReq req,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            BreakGlassGrant g = breakGlass.grant(caseId, auth.getName(), req.reason);
            return ResponseEntity.status(HttpStatus.CREATED).body(g);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @Data
    public static class GrantReq {
        private String reason;
    }
}
