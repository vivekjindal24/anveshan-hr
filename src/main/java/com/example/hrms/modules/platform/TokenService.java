package com.example.hrms.modules.platform;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class TokenService {

    private final CryptoService cryptoService;

    public TokenService(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    public String issue(String purpose, String tenantId, UUID resourceId, Duration ttl, UUID nonce) {
        Instant expiresAt = Instant.now().plus(ttl);
        String payload = purpose + "|" + tenantId + "|" + resourceId + "|" + expiresAt.getEpochSecond()
                + "|" + (nonce == null ? "" : nonce);
        return cryptoService.seal(payload);
    }

    public TokenPayload parse(String token) {
        try {
            String payload = cryptoService.open(token);
            String[] parts = payload.split("\\|", -1);
            if (parts.length != 5) {
                throw new IllegalArgumentException("Invalid token");
            }
            TokenPayload parsed = new TokenPayload(parts[0], parts[1], UUID.fromString(parts[2]),
                    Instant.ofEpochSecond(Long.parseLong(parts[3])),
                    parts[4].isBlank() ? null : UUID.fromString(parts[4]));
            if (parsed.expiresAt().isBefore(Instant.now())) {
                throw new IllegalArgumentException("Token expired");
            }
            return parsed;
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Invalid or expired token", exception);
        }
    }

    public record TokenPayload(String purpose, String tenantId, UUID resourceId, Instant expiresAt, UUID nonce) {
    }
}
