package com.adila.paymentgateway.domain.valueobjects;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Value object representing webhook deduplication key.
 * Composed of webhookId and payload hash to detect duplicate deliveries.
 */
public record DedupKey(String value) {

    private static final int MAX_LENGTH = 128;

    public DedupKey {
        Objects.requireNonNull(value, "DedupKey value cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("DedupKey cannot be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("DedupKey cannot exceed " + MAX_LENGTH + " characters");
        }
    }

    /**
     * Generate dedup key from webhook ID and payload.
     */
    public static DedupKey generate(String webhookId, String payload) {
        Objects.requireNonNull(webhookId, "webhookId cannot be null");
        Objects.requireNonNull(payload, "payload cannot be null");

        String payloadHash = hashPayload(payload);
        String key = webhookId + "|" + payloadHash;

        // Truncate if too long
        if (key.length() > MAX_LENGTH) {
            key = key.substring(0, MAX_LENGTH);
        }

        return new DedupKey(key);
    }

    /**
     * Generate dedup key from webhook ID only (when payload hash not needed).
     */
    public static DedupKey fromWebhookId(String webhookId) {
        Objects.requireNonNull(webhookId, "webhookId cannot be null");
        return new DedupKey(webhookId);
    }

    private static String hashPayload(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            // Return first 16 characters of hex string
            return HexFormat.of().formatHex(hash).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
