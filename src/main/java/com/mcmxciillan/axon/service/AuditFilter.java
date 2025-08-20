package com.mcmxciillan.axon.service;

import java.time.Instant;

public record AuditFilter(String actor, String action, Instant since, Instant until) {
    public static AuditFilter of(String actor, String action, Instant since, Instant until) {
        return new AuditFilter(actor, action, since, until);
    }
}
