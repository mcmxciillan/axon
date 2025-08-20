package com.mcmxciillan.axon.controller;

import java.net.URI;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.ClinicianProfile;
import com.mcmxciillan.axon.repository.ClinicianProfileRepository;

@RestController
@RequestMapping("/profiles")
public class ClinicianProfileController {

    private final ClinicianProfileRepository repo;

    public ClinicianProfileController(ClinicianProfileRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/{npi}")
    public ResponseEntity<ClinicianProfile> get(@PathVariable String npi) {
        Optional<ClinicianProfile> p = repo.findById(npi);
        return p.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasRole('CLINICIAN')")
    @PutMapping("/{npi}")
    public ResponseEntity<ClinicianProfile> upsert(@PathVariable String npi, @RequestBody ClinicianProfile body) {
        body.setNpi(npi);
        ClinicianProfile saved = repo.save(body);
        return ResponseEntity.ok(saved);
    }

    @PreAuthorize("hasRole('CLINICIAN')")
    @PostMapping
    public ResponseEntity<ClinicianProfile> create(@RequestBody ClinicianProfile body) {
        if (body.getNpi() == null || body.getNpi().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        if (repo.existsById(body.getNpi())) {
            return ResponseEntity.status(409).build();
        }
        ClinicianProfile saved = repo.save(body);
        return ResponseEntity.created(URI.create("/profiles/" + saved.getNpi())).body(saved);
    }

    @PreAuthorize("hasRole('CLINICIAN')")
    @DeleteMapping("/{npi}")
    public ResponseEntity<Void> delete(@PathVariable String npi) {
        if (!repo.existsById(npi))
            return ResponseEntity.notFound().build();
        repo.deleteById(npi);
        return ResponseEntity.noContent().build();
    }
}
