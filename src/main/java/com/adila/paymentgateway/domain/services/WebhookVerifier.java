package com.adila.paymentgateway.domain.services;

import com.adila.paymentgateway.domain.entities.SignatureRecord;
import com.adila.paymentgateway.domain.valueobjects.Signature;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/**
 * Domain service for verifying webhook authenticity.
 * Handles signature verification and timestamp validation.
 */
@Service
public class WebhookVerifier {

    private static final int DEFAULT_MAX_SKEW_SECONDS = 300; // 5 minutes

    /**
     * Verify webhook signature.
     * Actual implementation depends on provider (PayPal uses RSA).
     */
    public SignatureRecord verifySignature(Signature signature, String payload, String secret) {
        if (signature == null) {
            return SignatureRecord.invalid(null, "Signature is missing");
        }

        if (!signature.isCompleteForPayPal()) {
            return SignatureRecord.invalid(signature, "Incomplete signature data");
        }

        // For PayPal, verification is done via their API
        // This is a placeholder - actual verification in PayPalClientAdapter
        return SignatureRecord.builder()
                .signature(signature)
                .timestamp(Instant.now())
                .nonce(signature.transmissionId())
                .valid(true) // Placeholder - real verification done externally
                .build();
    }

    /**
     * Calculate timestamp skew in seconds.
     */
    public int calculateTimestampSkew(String transmissionTime) {
        if (transmissionTime == null) {
            return Integer.MAX_VALUE;
        }

        try {
            Instant webhookTime = Instant.parse(transmissionTime);
            Instant now = Instant.now();
            return (int) Math.abs(java.time.Duration.between(webhookTime, now).getSeconds());
        } catch (DateTimeParseException e) {
            return Integer.MAX_VALUE;
        }
    }

    /**
     * Check if timestamp skew is within allowed threshold.
     */
    public boolean isTimestampValid(String transmissionTime, int maxSkewSeconds) {
        int skew = calculateTimestampSkew(transmissionTime);
        return skew <= maxSkewSeconds;
    }

    /**
     * Check if timestamp skew is within default threshold (5 minutes).
     */
    public boolean isTimestampValid(String transmissionTime) {
        return isTimestampValid(transmissionTime, DEFAULT_MAX_SKEW_SECONDS);
    }

    /**
     * Verification result with details.
     */
    public record VerificationResult(
            boolean valid,
            int timestampSkewSeconds,
            String errorMessage
    ) {
        public static VerificationResult success(int skewSeconds) {
            return new VerificationResult(true, skewSeconds, null);
        }

        public static VerificationResult failure(String errorMessage) {
            return new VerificationResult(false, 0, errorMessage);
        }

        public static VerificationResult timestampFailure(int skewSeconds, int maxAllowed) {
            return new VerificationResult(
                    false,
                    skewSeconds,
                    String.format("Timestamp skew %d seconds exceeds maximum %d seconds",
                            skewSeconds, maxAllowed)
            );
        }
    }
}
