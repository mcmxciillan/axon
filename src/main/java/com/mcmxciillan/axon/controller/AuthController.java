package com.mcmxciillan.axon.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.repository.UserAccountRepository;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserAccountRepository accounts;

    public AuthController(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication auth) {
        if (auth == null)
            return Map.of("authenticated", false);
        List<String> roles = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        var base = new java.util.HashMap<String, Object>();
        base.put("authenticated", true);
        base.put("username", auth.getName());
        base.put("roles", roles);
        accounts.findByEmail(auth.getName().toLowerCase()).ifPresent(u -> {
            base.put("email", u.getEmail());
            base.put("firstName", u.getFirstName());
            base.put("lastName", u.getLastName());
            // Profile fields for account UI prefill
            base.put("bio", u.getBio());
            base.put("stateOfLicensure", u.getStateOfLicensure());
            base.put("licenseNumber", u.getLicenseNumber());
            String display = (u.getFirstName() != null ? u.getFirstName().trim() : "") +
                    (u.getLastName() != null ? (" " + u.getLastName().trim()) : "");
            display = display.isBlank() ? u.getName() : display.trim();
            base.put("displayName", display);
            base.put("verified", u.isVerified());
        });
        return base;
    }

    // Convenience redirects to static pages
    @GetMapping({ "/login", "/signin" })
    public org.springframework.web.servlet.view.RedirectView loginPage() {
        return new org.springframework.web.servlet.view.RedirectView("/login.html");
    }

    @GetMapping({ "/account" })
    public org.springframework.web.servlet.view.RedirectView accountPage() {
        return new org.springframework.web.servlet.view.RedirectView("/account.html");
    }

    @GetMapping({ "/dashboard" })
    public org.springframework.web.servlet.view.RedirectView dashboardPage() {
        return new org.springframework.web.servlet.view.RedirectView("/dashboard.html");
    }
}
