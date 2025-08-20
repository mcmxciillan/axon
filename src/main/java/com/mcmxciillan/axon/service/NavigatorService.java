package com.mcmxciillan.axon.service;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.NavigatorEntry;
import com.mcmxciillan.axon.repository.NavigatorEntryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NavigatorService {
    private final NavigatorEntryRepository repo;
    private static final String SORT_CREATED_AT = "createdAt";

    @Transactional
    public NavigatorEntry submit(String createdByEmail, String insurer, String plan, String state, String phone,
            String url, String notes) {
        NavigatorEntry e = new NavigatorEntry();
        e.setCreatedByEmail(createdByEmail);
        e.setInsurer(insurer);
        e.setPlan(plan);
        e.setState(state == null ? null : state.toUpperCase());
        e.setPhone(phone);
        e.setUrl(url);
        e.setNotes(notes);
        e.setStatus(NavigatorEntry.Status.PENDING);
        e.setCreatedAt(Instant.now());
        return repo.save(e);
    }

    @Transactional
    public NavigatorEntry decide(String id, String moderator, boolean approve) {
        NavigatorEntry e = repo.findById(id).orElseThrow();
        e.setStatus(approve ? NavigatorEntry.Status.APPROVED : NavigatorEntry.Status.REJECTED);
        e.setDecidedAt(Instant.now());
        e.setDecidedBy(moderator);
        return repo.save(e);
    }

    @Transactional(readOnly = true)
    public List<NavigatorEntry> listApproved(String state, String insurerContains) {
        boolean hasState = state != null && !state.isBlank();
        boolean hasIns = insurerContains != null && !insurerContains.isBlank();
        if (hasState && hasIns) {
            return repo.findByStatusAndStateIgnoreCaseAndInsurerContainingIgnoreCase(NavigatorEntry.Status.APPROVED,
                    state, insurerContains);
        } else if (hasState) {
            return repo.findByStatusAndStateIgnoreCase(NavigatorEntry.Status.APPROVED, state);
        } else if (hasIns) {
            return repo.findByStatusAndInsurerContainingIgnoreCase(NavigatorEntry.Status.APPROVED, insurerContains);
        } else {
            return repo.findByStatus(NavigatorEntry.Status.APPROVED);
        }
    }

    @Transactional(readOnly = true)
    public List<NavigatorEntry> listPending(String state) {
        if (state != null && !state.isBlank()) {
            return repo.findByStatusAndStateIgnoreCase(NavigatorEntry.Status.PENDING, state);
        }
        return repo.findByStatus(NavigatorEntry.Status.PENDING);
    }

    @Transactional(readOnly = true)
    public List<NavigatorEntry> listMine(String email, String state) {
        if (state != null && !state.isBlank()) {
            return repo.findByCreatedByEmailAndStateIgnoreCaseOrderByCreatedAtDesc(email, state);
        }
        return repo.findByCreatedByEmailOrderByCreatedAtDesc(email);
    }

    // Paged variants
    @Transactional(readOnly = true)
    public Page<NavigatorEntry> listApprovedPage(String state, String insurerContains, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size),
                Sort.by(Sort.Direction.DESC, SORT_CREATED_AT));
        boolean hasState = state != null && !state.isBlank();
        boolean hasIns = insurerContains != null && !insurerContains.isBlank();
        if (hasState && hasIns) {
            return repo.findByStatusAndStateIgnoreCaseAndInsurerContainingIgnoreCase(NavigatorEntry.Status.APPROVED,
                    state, insurerContains, pageable);
        } else if (hasState) {
            return repo.findByStatusAndStateIgnoreCase(NavigatorEntry.Status.APPROVED, state, pageable);
        } else if (hasIns) {
            return repo.findByStatusAndInsurerContainingIgnoreCase(NavigatorEntry.Status.APPROVED, insurerContains,
                    pageable);
        } else {
            return repo.findByStatus(NavigatorEntry.Status.APPROVED, pageable);
        }
    }

    @Transactional(readOnly = true)
    public Page<NavigatorEntry> listPendingPage(String state, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size),
                Sort.by(Sort.Direction.DESC, SORT_CREATED_AT));
        if (state != null && !state.isBlank()) {
            return repo.findByStatusAndStateIgnoreCase(NavigatorEntry.Status.PENDING, state, pageable);
        }
        return repo.findByStatus(NavigatorEntry.Status.PENDING, pageable);
    }

    @Transactional(readOnly = true)
    public Page<NavigatorEntry> listMinePage(String email, String state, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size),
                Sort.by(Sort.Direction.DESC, SORT_CREATED_AT));
        if (state != null && !state.isBlank()) {
            return repo.findByCreatedByEmailAndStateIgnoreCaseOrderByCreatedAtDesc(email, state, pageable);
        }
        return repo.findByCreatedByEmailOrderByCreatedAtDesc(email, pageable);
    }
}
