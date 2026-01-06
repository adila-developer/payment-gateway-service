package com.adila.paymentgateway.domain.valueobjects;

import java.util.Objects;

/**
 * Value object representing provider-specific reference identifiers.
 * Contains authorization ID, capture ID, and other provider references.
 */
public record ProviderRef(
        String authorizationId,
        String captureId,
        String transactionId
) {
    public ProviderRef {
        // At least one reference must be present
        if (authorizationId == null && captureId == null && transactionId == null) {
            throw new IllegalArgumentException("At least one provider reference must be provided");
        }
    }

    /**
     * Create with only authorization ID.
     */
    public static ProviderRef withAuthorization(String authorizationId) {
        return new ProviderRef(authorizationId, null, null);
    }

    /**
     * Create with only capture ID.
     */
    public static ProviderRef withCapture(String captureId) {
        return new ProviderRef(null, captureId, null);
    }

    /**
     * Create with both authorization and capture IDs.
     */
    public static ProviderRef withAuthAndCapture(String authorizationId, String captureId) {
        return new ProviderRef(authorizationId, captureId, null);
    }

    /**
     * Create with transaction ID (generic reference).
     */
    public static ProviderRef withTransaction(String transactionId) {
        return new ProviderRef(null, null, transactionId);
    }

    /**
     * Get the primary reference (first non-null).
     */
    public String getPrimaryRef() {
        if (captureId != null) return captureId;
        if (authorizationId != null) return authorizationId;
        return transactionId;
    }

    /**
     * Add capture ID to existing reference.
     */
    public ProviderRef withCaptureId(String captureId) {
        return new ProviderRef(this.authorizationId, captureId, this.transactionId);
    }
}
