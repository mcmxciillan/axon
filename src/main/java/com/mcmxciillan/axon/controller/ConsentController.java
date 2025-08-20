package com.mcmxciillan.axon.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.CaseConsent;
import com.mcmxciillan.axon.service.ConsentService;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cases/{id}/consents")
@RequiredArgsConstructor
public class ConsentController {

    private final ConsentService consentService;

    @PostMapping
    public ResponseEntity<Object> grant(@PathVariable("id") String caseId, @RequestBody GrantReq req,
            Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            CaseConsent c = consentService.grant(caseId, auth.getName(), req.scope);
            return ResponseEntity.status(HttpStatus.CREATED).body(c);
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping("/revoke")
    public ResponseEntity<Object> revoke(@PathVariable("id") String caseId, Authentication auth) {
        if (auth == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            CaseConsent c = consentService.revoke(caseId, auth.getName());
            return ResponseEntity.ok(c);
        } catch (IllegalStateException _) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("no active consent");
        } catch (SecurityException _) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @Data
    public static class GrantReq {
        private String scope;
    }
}
