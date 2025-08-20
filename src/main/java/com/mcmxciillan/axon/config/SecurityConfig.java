package com.mcmxciillan.axon.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@Profile({ "dev", "test" })
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, @Autowired(required = false) JwtAuthFilter jwt)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/register.html").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll() // consider
                                                                                           // profile-conditional
                                                                                           // exposure in prod
                        .requestMatchers("/actuator/prometheus").permitAll() // dev/test only
                        .requestMatchers("/forum.html", "/forum-thread.html", "/forum-moderation.html",
                                "/navigator.html", "/navigator-moderation.html", "/navigator-mine.html")
                        .permitAll()
                        .requestMatchers("/providers/**").permitAll() // dev-only, tighten later
                        .requestMatchers(HttpMethod.GET, "/forum/threads", "/forum/threads/*/posts", "/forum/threads/*")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/navigator", "/navigator/page").permitAll()
                        .requestMatchers(HttpMethod.POST, "/forum/threads", "/forum/threads/*/posts").authenticated()
                        .requestMatchers(HttpMethod.POST, "/forum/**").hasAnyRole("CLINICIAN", "MODERATOR")
                        .requestMatchers("/auth/register", "/auth/login", "/auth/logout", "/auth/verify",
                                "/auth/refresh",
                                // Public verification + reset endpoints
                                "/auth/verify/confirm", "/auth/reset/request", "/auth/reset/confirm")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/profiles/**").permitAll()
                        .requestMatchers("/auth/me").authenticated()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .formLogin(Customizer.withDefaults())
                .logout(Customizer.withDefaults());
        if (jwt != null) {
            http.addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }

}
