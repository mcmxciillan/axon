package com.mcmxciillan.axon.service.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class StorageService {

    @Value("${app.storage.root:./build/storage}")
    private String root;

    public String save(InputStream in, String keyHint) throws IOException {
        Path dir = Path.of(root).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String safeName = sanitizeFilename(keyHint);
        String key = java.util.UUID.randomUUID().toString() + (safeName.isEmpty() ? "" : ("-" + safeName));
        Path dest = dir.resolve(key).toAbsolutePath().normalize();
        if (!dest.startsWith(dir)) {
            throw new IOException("Invalid storage path");
        }
        Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
        return dest.toAbsolutePath().toString();
    }

    public Resource load(String storageKey) {
        return new FileSystemResource(storageKey);
    }

    public static String sha256(InputStream in) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = in.readAllBytes();
            byte[] digest = md.digest(buf);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest)
                sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IOException("checksum failure", e);
        }
    }

    private static String sanitizeFilename(String name) {
        if (name == null)
            return "";
        // Strip directory components
        String base = Path.of(name).getFileName().toString();
        // Remove suspicious characters
        base = base.replaceAll("[\\r\\n]", "");
        base = base.replaceAll("[^A-Za-z0-9._-]", "_");
        return base;
    }
}
