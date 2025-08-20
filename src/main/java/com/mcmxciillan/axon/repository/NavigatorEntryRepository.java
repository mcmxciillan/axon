package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.NavigatorEntry;

public interface NavigatorEntryRepository extends JpaRepository<NavigatorEntry, String> {
    List<NavigatorEntry> findByStatusAndStateIgnoreCase(NavigatorEntry.Status status, String state);

    List<NavigatorEntry> findByStatus(NavigatorEntry.Status status);

    List<NavigatorEntry> findByStatusAndInsurerContainingIgnoreCase(NavigatorEntry.Status status, String insurer);

    List<NavigatorEntry> findByStatusAndStateIgnoreCaseAndInsurerContainingIgnoreCase(NavigatorEntry.Status status,
            String state, String insurer);

    List<NavigatorEntry> findByCreatedByEmailOrderByCreatedAtDesc(String email);

    List<NavigatorEntry> findByCreatedByEmailAndStateIgnoreCaseOrderByCreatedAtDesc(String email, String state);

    // Paged variants
    Page<NavigatorEntry> findByStatus(NavigatorEntry.Status status, Pageable pageable);

    Page<NavigatorEntry> findByStatusAndStateIgnoreCase(NavigatorEntry.Status status, String state, Pageable pageable);

    Page<NavigatorEntry> findByStatusAndInsurerContainingIgnoreCase(NavigatorEntry.Status status, String insurer,
            Pageable pageable);

    Page<NavigatorEntry> findByStatusAndStateIgnoreCaseAndInsurerContainingIgnoreCase(NavigatorEntry.Status status,
            String state, String insurer, Pageable pageable);

    Page<NavigatorEntry> findByCreatedByEmailOrderByCreatedAtDesc(String email, Pageable pageable);

    Page<NavigatorEntry> findByCreatedByEmailAndStateIgnoreCaseOrderByCreatedAtDesc(String email, String state,
            Pageable pageable);
}
