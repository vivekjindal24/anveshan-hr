package com.example.hrms.modules.platform;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class CryptoService {

    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;

    private final byte[] key;
    private final SecureRandom random = new SecureRandom();

    public CryptoService(@Value("${app.security.token-key:}") String tokenKey,
                         @Value("${app.storage.encryption-key:}") String storageKey) {
        String secret = tokenKey == null || tokenKey.isBlank() ? storageKey : tokenKey;
        if (secret == null || secret.isBlank()) {
            this.key = null;
        } else {
            this.key = sha256(secret.getBytes(StandardCharsets.UTF_8));
        }
    }

    public boolean configured() {
        return key != null;
    }

    public byte[] encrypt(byte[] plaintext) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec(), new GCMParameterSpec(TAG_LENGTH, iv));
            byte[] encrypted = cipher.doFinal(plaintext);
            return ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to encrypt data", exception);
        }
    }

    public byte[] decrypt(byte[] ciphertext) {
        try {
            ByteBuffer buffer = ByteBuffer.wrap(ciphertext);
            byte[] iv = new byte[IV_LENGTH];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, keySpec(), new GCMParameterSpec(TAG_LENGTH, iv));
            return cipher.doFinal(encrypted);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to decrypt data", exception);
        }
    }

    public String seal(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(encrypt(value.getBytes(StandardCharsets.UTF_8)));
    }

    public String open(String value) {
        return new String(decrypt(Base64.getUrlDecoder().decode(value)), StandardCharsets.UTF_8);
    }

    public String sha256Hex(byte[] value) {
        return HexFormat.of().formatHex(sha256(value));
    }

    private SecretKeySpec keySpec() {
        if (key == null) {
            throw new IllegalStateException("APP_STORAGE_KEY or APP_SECURITY_TOKEN_KEY is required");
        }
        return new SecretKeySpec(key, "AES");
    }

    private byte[] sha256(byte[] value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value);
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
