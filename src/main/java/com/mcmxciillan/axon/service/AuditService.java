package com.mcmxciillan.axon.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.AuditEvent;
import com.mcmxciillan.axon.repository.AuditEventRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditEventRepository auditEvents;

    @Transactional
    public void addEvent(String actor, String action, String objectType, String objectId, String reason) {
        auditEvents.save(AuditEvent.of(actor, action, objectType, objectId, reason));
    }

    public Page<AuditEvent> list(String objectType, String objectId, int page, int size) {
        return auditEvents.findByObjectTypeAndObjectIdOrderByAtDesc(objectType, objectId, PageRequest.of(page, size));
    }

    public Page<AuditEvent> listFiltered(String objectType, String objectId, AuditFilter filter, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return auditEvents.findFiltered(objectType, objectId, emptyToNull(filter.actor()), emptyToNull(filter.action()),
                filter.since(), filter.until(), pageable);
    }

    /**
     * List all audit events for an object without pagination.
     */
    public java.util.List<AuditEvent> listAll(String objectType, String objectId) {
        return auditEvents.findByObjectTypeAndObjectIdOrderByAtDesc(objectType, objectId);
    }

    private static String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
