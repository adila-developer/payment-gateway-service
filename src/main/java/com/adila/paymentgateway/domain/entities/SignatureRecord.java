package com.adila.paymentgateway.domain.entities;

import com.adila.paymentgateway.domain.valueobjects.Signature;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Entity for tracking webhook signature verification.
 * Used to detect replay attacks and verify webhook authenticity.
 */
@Getter
@Builder
public class SignatureRecord {

    /**
     * The signature data from webhook headers.
     */
    private final Signature signature;

    /**
     * Timestamp when the webhook was received.
     */
    private final Instant timestamp;

    /**
     * Nonce for replay protection.
     */
    private final String nonce;

    /**
     * Whether the signature was valid.
     */
    private final boolean valid;

    /**
     * Verification error message (if invalid).
     */
    private final String errorMessage;

    /**
     * Validate the signature against a secret.
     */
    public static SignatureRecord validate(Signature signature, String secret, String payload) {
        // In real implementation, this would perform HMAC verification
        // For PayPal, it uses RSA signature verification with certificate

        if (signature == null) {
            return SignatureRecord.builder()
                    .signature(null)
                    .timestamp(Instant.now())
                    .valid(false)
                    .errorMessage("Signature is null")
                    .build();
        }

        // Placeholder - actual verification done in WebhookValidationService
        return SignatureRecord.builder()
                .signature(signature)
                .timestamp(Instant.now())
                .nonce(signature.transmissionId())
                .valid(true)
                .build();
    }

    /**
     * Create a record for a failed validation.
     */
    public static SignatureRecord invalid(Signature signature, String errorMessage) {
        return SignatureRecord.builder()
                .signature(signature)
                .timestamp(Instant.now())
                .nonce(signature != null ? signature.transmissionId() : null)
                .valid(false)
                .errorMessage(errorMessage)
                .build();
    }

    /**
     * Check if this signature has been seen before (replay).
     */
    public boolean isReplayed(SignatureRecord previousRecord) {
        if (previousRecord == null || this.nonce == null) {
            return false;
        }
        return this.nonce.equals(previousRecord.getNonce());
    }
}
