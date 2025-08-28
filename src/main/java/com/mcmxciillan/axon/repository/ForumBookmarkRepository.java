package com.mcmxciillan.axon.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.ForumBookmark;

public interface ForumBookmarkRepository extends JpaRepository<ForumBookmark, String> {
    boolean existsByUsernameAndThreadId(String username, String threadId);

    void deleteByUsernameAndThreadId(String username, String threadId);

    Page<ForumBookmark> findByUsernameOrderByCreatedAtDesc(String username, Pageable pageable);
}
