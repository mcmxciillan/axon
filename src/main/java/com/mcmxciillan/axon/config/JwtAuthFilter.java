package com.mcmxciillan.axon.config;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.mcmxciillan.axon.service.JwtService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@ConditionalOnBean(com.mcmxciillan.axon.service.JwtService.class)
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;

    public JwtAuthFilter(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!jwt.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = resolveToken(request);
        if (StringUtils.hasText(token) && jwt.validate(token)) {
            String sub = jwt.subject(token);
            if (sub != null) {
                var roles = jwt.roles(token);
                java.util.List<SimpleGrantedAuthority> auths;
                if (roles.isEmpty()) {
                    auths = java.util.List.of(new SimpleGrantedAuthority("ROLE_USER"));
                } else {
                    auths = roles.stream()
                            .map(r -> r.startsWith("ROLE_") ? r : ("ROLE_" + r))
                            .map(SimpleGrantedAuthority::new)
                            .toList();
                }
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(sub, null, auths);
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String fromCookie = tokenFromCookie(request);
        if (StringUtils.hasText(fromCookie))
            return fromCookie;
        return tokenFromAuthzHeader(request);
    }

    private String tokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null)
            return null;
        for (Cookie c : request.getCookies()) {
            if ("AXON_JWT".equals(c.getName()))
                return c.getValue();
        }
        return null;
    }

    private String tokenFromAuthzHeader(HttpServletRequest request) {
        String authz = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authz) && authz.startsWith("Bearer ")) {
            return authz.substring(7);
        }
        return null;
    }
}
