package com.adila.paymentgateway.domain.entities;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Entity representing a 3-D Secure challenge for card payments.
 * Contains ACS URL and challenge request for 3DS verification.
 */
@Getter
@Builder
public class ThreeDSChallenge {

    /**
     * Access Control Server URL for 3DS authentication.
     */
    private final String acsUrl;

    /**
     * Challenge request data (CReq) to send to ACS.
     */
    private final String creq;

    /**
     * Challenge expiration time.
     */
    private final Instant expiresAt;

    /**
     * Transaction ID for correlation.
     */
    private final String transactionId;

    /**
     * Whether the challenge has been completed.
     */
    private boolean completed;

    /**
     * Result of the challenge (if completed).
     */
    private String result;

    /**
     * Start the 3DS challenge process.
     * Returns the data needed to initiate the challenge with the user.
     */
    public ThreeDSChallengeData start() {
        if (isExpired()) {
            throw new IllegalStateException("3DS challenge has expired");
        }
        return new ThreeDSChallengeData(acsUrl, creq, transactionId);
    }

    /**
     * Complete the 3DS challenge with result.
     */
    public void complete(String result) {
        if (completed) {
            throw new IllegalStateException("3DS challenge already completed");
        }
        this.completed = true;
        this.result = result;
    }

    /**
     * Check if the challenge has expired.
     */
    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    /**
     * Data needed to initiate 3DS challenge with user.
     */
    public record ThreeDSChallengeData(String acsUrl, String creq, String transactionId) {
    }
}
