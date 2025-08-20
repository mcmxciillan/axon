package com.mcmxciillan.axon.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    @org.springframework.beans.factory.annotation.Value("${app.email.log-tokens:true}")
    private boolean logTokens;

    public void sendVerificationToken(String email, String token) {
        if (logTokens) {
            log.info("[EmailService] Verification token for {}: {}", email, token);
        }
    }

    public void sendResetToken(String email, String token) {
        if (logTokens) {
            log.info("[EmailService] Reset token for {}: {}", email, token);
        }
    }
}
