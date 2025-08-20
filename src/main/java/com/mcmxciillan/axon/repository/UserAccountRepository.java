package com.mcmxciillan.axon.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.UserAccount;

public interface UserAccountRepository extends JpaRepository<UserAccount, String> {
    Optional<UserAccount> findByEmail(String email);
}
