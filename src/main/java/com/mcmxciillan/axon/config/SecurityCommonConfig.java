package com.mcmxciillan.axon.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Common security beans that should be available regardless of active profile.
 * Profile-specific configs (dev/test/prod) can still override these by
 * defining their own beans.
 */
@Configuration
public class SecurityCommonConfig {

    @Bean
    @ConditionalOnMissingBean(PasswordEncoder.class)
    public PasswordEncoder passwordEncoder() {
        // Delegating encoder supports {bcrypt}, {noop}, etc., enabling test/dev users
        // with {noop} while allowing bcrypt for real accounts.
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
