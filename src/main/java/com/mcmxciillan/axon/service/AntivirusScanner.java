package com.mcmxciillan.axon.service;

/**
 * Pluggable antivirus scan hook. Implementations may integrate with a real AV
 * engine.
 * Default bean in this project is a no-op scanner for dev/test.
 */
public interface AntivirusScanner {
    /**
     * Scan the provided content. Implementations should throw an exception if
     * malware is detected.
     */
    void scan(byte[] content, String filename, String contentType);
}
