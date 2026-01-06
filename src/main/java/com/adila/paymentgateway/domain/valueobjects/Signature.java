package com.adila.paymentgateway.domain.valueobjects;

import java.util.Objects;

/**
 * Value object representing webhook signature data for verification.
 * Contains the raw signature and related verification data.
 */
public record Signature(
        String transmissionId,
        String transmissionTime,
        String transmissionSig,
        String authAlgo,
        String certUrl
) {
    public Signature {
        Objects.requireNonNull(transmissionId, "Transmission ID cannot be null");
        Objects.requireNonNull(transmissionTime, "Transmission time cannot be null");
        Objects.requireNonNull(transmissionSig, "Transmission signature cannot be null");
    }

    /**
     * Create signature from PayPal webhook headers.
     */
    public static Signature fromPayPalHeaders(
            String transmissionId,
            String transmissionTime,
            String transmissionSig,
            String authAlgo,
            String certUrl) {
        return new Signature(transmissionId, transmissionTime, transmissionSig, authAlgo, certUrl);
    }

    /**
     * Check if all required fields for PayPal verification are present.
     */
    public boolean isCompleteForPayPal() {
        return transmissionId != null && !transmissionId.isBlank()
                && transmissionTime != null && !transmissionTime.isBlank()
                && transmissionSig != null && !transmissionSig.isBlank()
                && certUrl != null && !certUrl.isBlank();
    }
}
