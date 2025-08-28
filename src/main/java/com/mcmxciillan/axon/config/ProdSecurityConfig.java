package com.mcmxciillan.axon.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@Configuration
@Profile("prod")
@EnableMethodSecurity
public class ProdSecurityConfig {
    private static final String FORUM_THREADS_WILDCARD = "/forum/threads/*";
    private static final String FORUM_POSTS_WILDCARD = "/forum/posts/*";
    private static final Logger log = LoggerFactory.getLogger(ProdSecurityConfig.class);

    @Value("${app.cors.allowed-origins:}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            @org.springframework.beans.factory.annotation.Autowired(required = false) JwtAuthFilter jwt)
            throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/register.html", "/login.html",
                                "/account.html")
                        .permitAll()
                        .requestMatchers("/dashboard.html").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers("/forum.html", "/forum-thread.html", "/forum-moderation.html",
                                "/navigator.html", "/navigator-moderation.html", "/navigator-mine.html",
                                "/clinician-assistant.html")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/providers/**").permitAll() // read-only public
                        .requestMatchers(HttpMethod.GET, "/profiles/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/forum/threads", "/forum/threads/*/posts",
                                FORUM_THREADS_WILDCARD,
                                "/forum/topics/suggest")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/forum/threads/mine", "/forum/posts/mine", "/forum/me/stats",
                                "/forum/threads/mine/pending", "/forum/posts/mine/pending")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/navigator", "/navigator/page").permitAll()
                        .requestMatchers(HttpMethod.POST, "/forum/threads", "/forum/threads/*/posts").authenticated()
                        .requestMatchers("/ai/**").hasAnyRole("CLINICIAN", "MODERATOR")
                        .requestMatchers(HttpMethod.POST, "/forum/threads/*/bookmark").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/forum/threads/*/bookmark").authenticated()
                        .requestMatchers(HttpMethod.GET, "/forum/bookmarks").authenticated()
                        .requestMatchers(HttpMethod.PUT, FORUM_THREADS_WILDCARD, FORUM_POSTS_WILDCARD).authenticated()
                        .requestMatchers(HttpMethod.DELETE, FORUM_THREADS_WILDCARD, FORUM_POSTS_WILDCARD)
                        .authenticated()
                        .requestMatchers(HttpMethod.POST, "/forum/**").hasAnyRole("CLINICIAN", "MODERATOR")
                        .requestMatchers("/auth/register", "/auth/login", "/auth/logout", "/auth/verify").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .formLogin(form -> form.loginPage("/login.html").permitAll())
                .logout(Customizer.withDefaults())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(apiAwareEntryPoint()));
        if (jwt != null) {
            http.addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }

    @Bean
    CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        if (allowedOrigins != null && !allowedOrigins.isBlank()) {
            for (String origin : allowedOrigins.split(",")) {
                String o = origin.trim();
                if (!o.isEmpty())
                    config.addAllowedOriginPattern(o);
            }
        }
        config.addAllowedHeader("*");
        config.addAllowedMethod("GET");
        config.addAllowedMethod("POST");
        config.addAllowedMethod("PUT");
        config.addAllowedMethod("DELETE");
        config.setAllowCredentials(true);
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }

    @Bean
    AuthenticationEntryPoint apiAwareEntryPoint() {
        return new AuthenticationEntryPoint() {
            @Override
            public void commence(HttpServletRequest request, HttpServletResponse response,
                    org.springframework.security.core.AuthenticationException authException) throws IOException {
                String accept = request.getHeader("Accept");
                boolean wantsJson = accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE);
                if (wantsJson || request.getRequestURI().startsWith("/providers")
                        || request.getRequestURI().startsWith("/profiles")) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    try {
                        response.getWriter().write("{\"error\":\"unauthorized\"}");
                    } catch (IOException e) {
                        log.debug("Failed to write unauthorized JSON body: {}", e.getMessage());
                    }
                } else {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                }
                // reference exception to satisfy static analysis
                if (authException != null && log.isTraceEnabled())
                    log.trace("AuthException: {}", authException.getMessage());
            }
        };
    }

}
