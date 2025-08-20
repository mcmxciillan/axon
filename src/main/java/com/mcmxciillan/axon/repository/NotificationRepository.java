package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.Notification;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    Page<Notification> findByUsernameOrderByCreatedAtDesc(String username, Pageable pageable);

    long countByUsernameAndReadAtIsNull(String username);

    List<Notification> findTop20ByUsernameAndReadAtIsNullOrderByCreatedAtDesc(String username);
}
