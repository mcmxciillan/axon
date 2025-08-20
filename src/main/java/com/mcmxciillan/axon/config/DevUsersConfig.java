package com.mcmxciillan.axon.config;

import java.security.SecureRandom;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
@Profile({ "dev", "test" })
public class DevUsersConfig {
    private static final Logger log = LoggerFactory.getLogger(DevUsersConfig.class);
    private static final String NOOP = "{noop}";

    @Value("${app.dev.user.pass:}")
    private String userPassProp;

    @Value("${app.dev.clin.pass:}")
    private String clinPassProp;

    @Value("${app.dev.clin2.pass:}")
    private String clin2PassProp;

    @Value("${app.dev.moderator.pass:}")
    private String moderatorPassProp;

    @Bean
    public UserDetailsService users() {
        String userPass = (userPassProp != null && !userPassProp.isBlank())
                ? userPassProp
                : System.getenv().getOrDefault("APP_DEV_USER_PASS", randomPass());
        String clinPass = (clinPassProp != null && !clinPassProp.isBlank())
                ? clinPassProp
                : System.getenv().getOrDefault("APP_DEV_CLIN_PASS", randomPass());
        String clin2Pass = (clin2PassProp != null && !clin2PassProp.isBlank())
                ? clin2PassProp
                : System.getenv().getOrDefault("APP_DEV_CLIN2_PASS", "");
        boolean hasClin2 = clin2Pass != null && !clin2Pass.isBlank();
        String moderatorPass = (moderatorPassProp != null && !moderatorPassProp.isBlank())
                ? moderatorPassProp
                : System.getenv().getOrDefault("APP_DEV_MODERATOR_PASS", "");
        boolean hasModerator = moderatorPass != null && !moderatorPass.isBlank();
        log.info(
                "Dev users enabled. user/password provided via env or random. Username: 'user' (USER), 'clinician' (CLINICIAN){}{}",
                hasClin2 ? ", 'clinician2' (CLINICIAN)" : "",
                hasModerator ? ", 'moderator' (MODERATOR)" : "");

        UserDetails user = User.withUsername("user").password(NOOP + userPass).roles("USER").build();
        UserDetails clinician = User.withUsername("clinician").password(NOOP + clinPass).roles("CLINICIAN").build();
        if (hasClin2 && hasModerator) {
            UserDetails clinician2 = User.withUsername("clinician2").password(NOOP + clin2Pass).roles("CLINICIAN")
                    .build();
            UserDetails moderator = User.withUsername("moderator").password(NOOP + moderatorPass).roles("MODERATOR")
                    .build();
            return new InMemoryUserDetailsManager(user, clinician, clinician2, moderator);
        } else if (hasClin2) {
            UserDetails clinician2 = User.withUsername("clinician2").password(NOOP + clin2Pass).roles("CLINICIAN")
                    .build();
            return new InMemoryUserDetailsManager(user, clinician, clinician2);
        } else if (hasModerator) {
            UserDetails moderator = User.withUsername("moderator").password(NOOP + moderatorPass).roles("MODERATOR")
                    .build();
            return new InMemoryUserDetailsManager(user, clinician, moderator);
        } else {
            return new InMemoryUserDetailsManager(user, clinician);
        }
    }

    private static String randomPass() {
        byte[] b = new byte[8];
        new SecureRandom().nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
