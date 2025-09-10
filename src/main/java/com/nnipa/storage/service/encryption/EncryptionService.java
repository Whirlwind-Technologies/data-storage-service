package com.nnipa.storage.service.encryption;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for data encryption and decryption.
 */
@Slf4j
@Service
public class EncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    @Value("${storage.encryption.algorithm:AES256}")
    private String encryptionAlgorithm;

    // In production, this would integrate with a KMS or Vault
    private final Map<String, SecretKey> keyStore = new ConcurrentHashMap<>();

    /**
     * Encrypt data and return encrypted bytes with key ID.
     */
    public EncryptedData encrypt(byte[] data) {
        try {
            // Generate or retrieve encryption key
            String keyId = UUID.randomUUID().toString();
            SecretKey key = generateKey();
            keyStore.put(keyId, key);

            // Generate IV
            byte[] iv = new byte[GCM_IV_LENGTH];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);

            // Encrypt
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
            byte[] cipherText = cipher.doFinal(data);

            // Combine IV and cipher text
            byte[] encrypted = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, encrypted, 0, iv.length);
            System.arraycopy(cipherText, 0, encrypted, iv.length, cipherText.length);

            return new EncryptedData(encrypted, keyId);

        } catch (Exception e) {
            log.error("Encryption failed", e);
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypt data using the specified key ID.
     */
    public byte[] decrypt(byte[] encryptedData, String keyId) {
        try {
            // Retrieve key
            SecretKey key = keyStore.get(keyId);
            if (key == null) {
                // In production, would retrieve from KMS/Vault
                throw new RuntimeException("Encryption key not found: " + keyId);
            }

            // Extract IV and cipher text
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] cipherText = new byte[encryptedData.length - GCM_IV_LENGTH];
            System.arraycopy(encryptedData, 0, iv, 0, iv.length);
            System.arraycopy(encryptedData, iv.length, cipherText, 0, cipherText.length);

            // Decrypt
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);

            return cipher.doFinal(cipherText);

        } catch (Exception e) {
            log.error("Decryption failed", e);
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * Generate a new AES key.
     */
    private SecretKey generateKey() {
        try {
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(256);
            return keyGen.generateKey();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate encryption key", e);
        }
    }

    /**
     * Rotate encryption key for a given key ID.
     */
    public String rotateKey(String oldKeyId) {
        SecretKey oldKey = keyStore.get(oldKeyId);
        if (oldKey == null) {
            throw new RuntimeException("Key not found for rotation: " + oldKeyId);
        }

        String newKeyId = UUID.randomUUID().toString();
        SecretKey newKey = generateKey();
        keyStore.put(newKeyId, newKey);

        log.info("Rotated encryption key from {} to {}", oldKeyId, newKeyId);

        return newKeyId;
    }

    /**
     * Record for encrypted data with key ID.
     */
    public record EncryptedData(byte[] data, String keyId) {}
}