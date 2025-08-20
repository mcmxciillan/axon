package com.mcmxciillan.axon.service;

import org.springframework.stereotype.Component;

/**
 * Default no-op scanner used by default in all profiles. Replace with a real
 * implementation in prod if desired.
 */
@Component
public class NoopAntivirusScanner implements AntivirusScanner {
    @Override
    public void scan(byte[] content, String filename, String contentType) {
        // Intentionally no-op
    }
}
