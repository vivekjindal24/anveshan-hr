package com.example.hrms.modules.platform;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class LocalFileStorage {

    private final Path basePath;
    private final CryptoService cryptoService;
    private final DocumentScanner documentScanner;

    public LocalFileStorage(@Value("${app.storage.path:./data/files}") String basePath,
                            CryptoService cryptoService,
                            DocumentScanner documentScanner) {
        this.basePath = Path.of(basePath).toAbsolutePath().normalize();
        this.cryptoService = cryptoService;
        this.documentScanner = documentScanner;
    }

    public String store(String tenantId, UUID documentId, String extension, byte[] content) {
        documentScanner.scan(content);
        String tenant = safeSegment(tenantId);
        String key = tenant + "/" + documentId + "." + extension;
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, cryptoService.encrypt(content));
            return key;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to store document", exception);
        }
    }

    public byte[] read(String storageKey) {
        try {
            return cryptoService.decrypt(Files.readAllBytes(resolve(storageKey)));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read document", exception);
        }
    }

    private Path resolve(String storageKey) {
        Path target = basePath.resolve(storageKey).normalize();
        if (!target.startsWith(basePath)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return target;
    }

    private String safeSegment(String value) {
        String normalized = value == null ? "unknown" : value.replaceAll("[^A-Za-z0-9_-]", "_");
        return normalized.isBlank() ? "unknown" : normalized;
    }
}
