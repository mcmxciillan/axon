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
@Profile({ "dev", "test", "docker" })
@EnableMethodSecurity
public class SecurityConfig {
    private static final String FORUM_THREADS_WILDCARD = "/forum/threads/*";
    private static final String FORUM_POSTS_WILDCARD = "/forum/posts/*";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, @Autowired(required = false) JwtAuthFilter jwt)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/register.html", "/login.html",
                                "/account.html")
                        .permitAll()
                        .requestMatchers("/dashboard.html").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll() // consider
                                                                                           // profile-conditional
                                                                                           // exposure in prod
                        .requestMatchers("/actuator/prometheus").permitAll() // dev/test only
                        .requestMatchers("/forum.html", "/forum-thread.html", "/forum-moderation.html",
                                "/navigator.html", "/navigator-moderation.html", "/navigator-mine.html",
                                "/clinician-assistant.html")
                        .permitAll()
                        .requestMatchers("/providers/**").permitAll() // dev-only, tighten later
                        .requestMatchers(HttpMethod.GET, "/forum/threads", "/forum/threads/*/posts",
                                FORUM_THREADS_WILDCARD,
                                "/forum/topics/suggest")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/forum/threads/mine", "/forum/posts/mine", "/forum/me/stats",
                                "/forum/threads/mine/pending", "/forum/posts/mine/pending")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/navigator", "/navigator/page").permitAll()
                        .requestMatchers(HttpMethod.POST, "/forum/threads", "/forum/threads/*/posts").authenticated()
                        // Reporting inappropriate content is allowed for any authenticated user
                        .requestMatchers(HttpMethod.POST, "/forum/threads/*/report", "/forum/posts/*/report")
                        .authenticated()
                        .requestMatchers("/ai/**").hasAnyRole("CLINICIAN", "MODERATOR")
                        .requestMatchers(HttpMethod.POST, "/forum/threads/*/bookmark").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/forum/threads/*/bookmark").authenticated()
                        .requestMatchers(HttpMethod.GET, "/forum/bookmarks").authenticated()
                        .requestMatchers(HttpMethod.PUT, FORUM_THREADS_WILDCARD, FORUM_POSTS_WILDCARD).authenticated()
                        .requestMatchers(HttpMethod.DELETE, FORUM_THREADS_WILDCARD, FORUM_POSTS_WILDCARD)
                        .authenticated()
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
                .formLogin(form -> form.loginPage("/login.html").permitAll())
                .logout(Customizer.withDefaults());
        if (jwt != null) {
            http.addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }

}
